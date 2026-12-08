import Link from "next/link";

type NoteCardProps = {
  id: string;
  title: string;
  content: string;
};

export default function NoteCard({ id, title, content }: NoteCardProps) {
  const preview = content.length > 150 ? `${content.slice(0, 150)}…` : content;

  return (
    <Link href={`/notes/${encodeURIComponent(id)}`} className="block rounded border p-4">
      <h2 className="font-semibold">{title}</h2>
      <p className="whitespace-pre-wrap">{preview}</p>
    </Link>
  );
}
