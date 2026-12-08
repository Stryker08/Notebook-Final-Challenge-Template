import { Module } from '@nestjs/common';
import { AppController } from './app.controller.js';
import { AppService } from './app.service.js';
import { FirebaseService } from './firebase.service.js';
import { AuthGuard } from './auth.guard.js';
import { NotesController } from './notes/notes.controller.js';
import { NotesService } from './notes/notes.service.js';

@Module({
  imports: [],
  controllers: [AppController, NotesController],
  providers: [AppService, FirebaseService, AuthGuard, NotesService],
})
export class AppModule {}
