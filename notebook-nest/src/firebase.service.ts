import { Injectable, type OnModuleInit } from '@nestjs/common';
import { accessSync, constants } from 'node:fs';
import { applicationDefault, initializeApp } from 'firebase-admin/app';
import { getFirestore } from 'firebase-admin/firestore';

@Injectable()
export class FirebaseService implements OnModuleInit {
  readonly app;
  readonly firestore;

  constructor() {
    const credentialsPath = process.env.GOOGLE_APPLICATION_CREDENTIALS;
    if (!credentialsPath) {
      throw new Error('GOOGLE_APPLICATION_CREDENTIALS must be set');
    }

    accessSync(credentialsPath, constants.R_OK);
    this.app = initializeApp({
      credential: applicationDefault(),
      projectId: 'pocket-notebook-f67c4',
    });
    this.firestore = getFirestore(this.app);
  }

  async onModuleInit(): Promise<void> {
    try {
      await this.firestore.collection('notes').limit(1).get();
    } catch (error) {
      throw new Error('Could not connect to Firestore during startup', { cause: error });
    }
  }
}
