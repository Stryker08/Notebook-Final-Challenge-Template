import 'reflect-metadata';
import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { NotFoundException } from '@nestjs/common';
import { NotesService } from '../dist/notes/notes.service.js';
import type { FirebaseService } from '../src/firebase.service.js';

function makeService() {
  const timestamp = { toDate: () => new Date('2026-01-01T00:00:00.000Z') };
  const records = new Map([
    ['note-a', { ownerUid: 'user-a', title: 'First', content: 'Private note', createdAt: timestamp, updatedAt: timestamp }],
    ['note-b', { ownerUid: 'user-b', title: 'Second', content: 'Other note', createdAt: timestamp, updatedAt: timestamp }],
  ]);
  const collection = {
    doc: (id: string) => ({ id, get: async () => ({ id, data: () => records.get(id) }) }),
    where: (_field: string, _operator: string, ownerUid: string) => ({
      get: async () => ({ docs: [...records.entries()]
        .filter(([, note]) => note.ownerUid === ownerUid)
        .map(([id, note]) => ({ id, data: () => note })) }),
    }),
  };
  const firestore = {
    collection: () => collection,
    runTransaction: async (operation: (transaction: {
      get: (ref: { id: string }) => Promise<{ data: () => unknown }>;
      update: (ref: { id: string }, changes: object) => void;
      delete: (ref: { id: string }) => void;
    }) => Promise<void>) => operation({
      get: async (ref) => ({ data: () => records.get(ref.id) }),
      update: (ref, changes) => {
        const note = records.get(ref.id);
        if (note) records.set(ref.id, { ...note, ...changes });
      },
      delete: (ref) => { records.delete(ref.id); },
    }),
  };
  const firebase = { firestore } as unknown as FirebaseService;
  return { service: new NotesService(firebase), records };
}

describe('NotesService ownership', () => {
  it('returns only the requesting user’s notes', async () => {
    const { service } = makeService();
    const notes = await service.findAll('user-a');
    assert.deepEqual(notes.map((note) => note.id), ['note-a']);
  });

  it('allows the owner to read a note', async () => {
    const { service } = makeService();
    const note = await service.findOne('user-a', 'note-a');
    assert.equal(note.title, 'First');
    assert.equal(note.ownerUid, 'user-a');
  });

  it('returns not found for another user’s note or a missing note', async () => {
    const { service } = makeService();
    await assert.rejects(service.findOne('user-b', 'note-a'), NotFoundException);
    await assert.rejects(service.findOne('user-a', 'missing'), NotFoundException);
  });

  it('does not let another user update a note', async () => {
    const { service, records } = makeService();
    await assert.rejects(service.update('user-b', 'note-a', { title: 'Changed' }), NotFoundException);
    assert.equal(records.get('note-a')?.title, 'First');
  });

  it('does not let another user delete a note', async () => {
    const { service, records } = makeService();
    await assert.rejects(service.remove('user-b', 'note-a'), NotFoundException);
    assert.equal(records.has('note-a'), true);
  });
});
