import { IsString, Matches, ValidateIf } from 'class-validator';

export class UpdateNoteDto {
  @ValidateIf((_, value: unknown) => value !== undefined)
  @IsString()
  @Matches(/\S/, { message: 'title must not be empty or whitespace' })
  title?: string;

  @ValidateIf((_, value: unknown) => value !== undefined)
  @IsString()
  @Matches(/\S/, { message: 'content must not be empty or whitespace' })
  content?: string;
}
