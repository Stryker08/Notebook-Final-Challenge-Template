import type { Timestamp } from 'firebase-admin/firestore';

export interface Note {
  ownerUid: string;
  title: string;
  content: string;
  createdAt: Timestamp;
  updatedAt: Timestamp;
}
