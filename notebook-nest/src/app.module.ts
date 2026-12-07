import { Module } from '@nestjs/common';
import { AppController } from './app.controller.js';
import { AppService } from './app.service.js';
import { FirebaseService } from './firebase.service.js';
import { AuthGuard } from './auth.guard.js';

@Module({
  imports: [],
  controllers: [AppController],
  providers: [AppService, FirebaseService, AuthGuard],
})
export class AppModule {}
