import { Injectable } from '@nestjs/common';
import { accessSync, constants } from 'node:fs';
import { applicationDefault, initializeApp } from 'firebase-admin/app';

@Injectable()
export class FirebaseService {
  readonly app;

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
  }
}
