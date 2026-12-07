import { Controller, Get, Req, UseGuards } from '@nestjs/common';
import type { Request } from 'express';
import type { DecodedIdToken } from 'firebase-admin/auth';
import { AppService } from './app.service.js';
import { AuthGuard } from './auth.guard.js';

@Controller()
export class AppController {
  constructor(private readonly appService: AppService) {}

  @Get()
  getHello(): string {
    return this.appService.getHello();
  }

  @Get('authed')
  @UseGuards(AuthGuard)
  getAuthed(@Req() request: Request & { user: DecodedIdToken }): { uid: string } {
    return { uid: request.user.uid };
  }
}
