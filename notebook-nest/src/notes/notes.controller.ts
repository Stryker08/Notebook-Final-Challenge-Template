import { Body, Controller, Delete, Get, Param, Patch, Post, Put, Req, UseGuards, UsePipes, ValidationPipe } from '@nestjs/common';
import type { Request } from 'express';
import type { DecodedIdToken } from 'firebase-admin/auth';
import { AuthGuard } from '../auth.guard.js';
import { CreateNoteDto } from './create-note.dto.js';
import { NotesService } from './notes.service.js';
import { UpdateNoteDto } from './update-note.dto.js';

@Controller('notes')
@UseGuards(AuthGuard)
export class NotesController {
  constructor(private readonly notes: NotesService) {}

  @Get()
  findAll(@Req() request: Request & { user: DecodedIdToken }) {
    return this.notes.findAll(request.user.uid);
  }

  @Get(':id')
  findOne(@Req() request: Request & { user: DecodedIdToken }, @Param('id') id: string) {
    return this.notes.findOne(request.user.uid, id);
  }

  @Patch(':id')
  @UsePipes(new ValidationPipe({ whitelist: true }))
  update(@Req() request: Request & { user: DecodedIdToken }, @Param('id') id: string, @Body() input: UpdateNoteDto) {
    return this.notes.update(request.user.uid, id, input);
  }

  @Put(':id')
  @UsePipes(new ValidationPipe({ whitelist: true }))
  replace(@Req() request: Request & { user: DecodedIdToken }, @Param('id') id: string, @Body() input: UpdateNoteDto) {
    return this.notes.update(request.user.uid, id, input);
  }

  @Delete(':id')
  remove(@Req() request: Request & { user: DecodedIdToken }, @Param('id') id: string) {
    return this.notes.remove(request.user.uid, id);
  }

  @Post()
  @UsePipes(new ValidationPipe({ whitelist: true }))
  create(@Req() request: Request & { user: DecodedIdToken }, @Body() input: CreateNoteDto) {
    return this.notes.create(request.user.uid, input);
  }
}
