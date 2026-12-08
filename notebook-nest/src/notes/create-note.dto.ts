import { IsString, Matches } from 'class-validator';

export class CreateNoteDto {
  @IsString()
  @Matches(/\S/, { message: 'title must not be empty or whitespace' })
  title!: string;

  @IsString()
  @Matches(/\S/, { message: 'content must not be empty or whitespace' })
  content!: string;
}
