import { BadRequestException, Injectable, NotFoundException } from '@nestjs/common';
import { FieldValue } from 'firebase-admin/firestore';
import { FirebaseService } from '../firebase.service.js';
import type { CreateNoteDto } from './create-note.dto.js';
import type { Note } from './note.js';
import type { UpdateNoteDto } from './update-note.dto.js';

@Injectable()
export class NotesService {
  constructor(private readonly firebase: FirebaseService) {}

  async findAll(ownerUid: string) {
    const snapshot = await this.firebase.firestore.collection('notes')
      .where('ownerUid', '==', ownerUid).get();
    return snapshot.docs.map((document) => {
      const note = document.data() as Note;
      return {
        id: document.id,
        ownerUid: note.ownerUid,
        title: note.title,
        content: note.content,
        createdAt: note.createdAt.toDate().toISOString(),
        updatedAt: note.updatedAt.toDate().toISOString(),
      };
    });
  }

  async findOne(ownerUid: string, id: string) {
    const document = await this.firebase.firestore.collection('notes').doc(id).get();
    const note = document.data() as Note | undefined;
    if (!note || note.ownerUid !== ownerUid) {
      throw new NotFoundException('Note not found');
    }
    return {
      id: document.id,
      ownerUid: note.ownerUid,
      title: note.title,
      content: note.content,
      createdAt: note.createdAt.toDate().toISOString(),
      updatedAt: note.updatedAt.toDate().toISOString(),
    };
  }

  async update(ownerUid: string, id: string, input: UpdateNoteDto) {
    if (input.title === undefined && input.content === undefined) {
      throw new BadRequestException('Provide a title or content to update');
    }

    const reference = this.firebase.firestore.collection('notes').doc(id);
    await this.firebase.firestore.runTransaction(async (transaction) => {
      const document = await transaction.get(reference);
      const note = document.data() as Note | undefined;
      if (!note || note.ownerUid !== ownerUid) {
        throw new NotFoundException('Note not found');
      }
      transaction.update(reference, {
        ...(input.title !== undefined && { title: input.title }),
        ...(input.content !== undefined && { content: input.content }),
        updatedAt: FieldValue.serverTimestamp(),
      });
    });
    return this.findOne(ownerUid, id);
  }

  async remove(ownerUid: string, id: string) {
    const reference = this.firebase.firestore.collection('notes').doc(id);
    await this.firebase.firestore.runTransaction(async (transaction) => {
      const document = await transaction.get(reference);
      const note = document.data() as Note | undefined;
      if (!note || note.ownerUid !== ownerUid) {
        throw new NotFoundException('Note not found');
      }
      transaction.delete(reference);
    });
    return { message: 'Note deleted' };
  }

  async create(ownerUid: string, input: CreateNoteDto) {
    const reference = this.firebase.firestore.collection('notes').doc();
    await reference.set({
      ownerUid,
      title: input.title,
      content: input.content,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    const snapshot = await reference.get();
    const note = snapshot.data() as Note;
    return {
      id: snapshot.id,
      ownerUid: note.ownerUid,
      title: note.title,
      content: note.content,
      createdAt: note.createdAt.toDate().toISOString(),
      updatedAt: note.updatedAt.toDate().toISOString(),
    };
  }
}
