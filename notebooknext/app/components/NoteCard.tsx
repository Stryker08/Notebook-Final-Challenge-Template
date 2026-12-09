type NoteCardProps = {
  id: string;
  title: string;
  content: string;
  onOpen: () => void;
};

export default function NoteCard({ id, title, content, onOpen }: NoteCardProps) {
  const preview = content.length > 150 ? `${content.slice(0, 150)}…` : content;
  const colors = ["#cfe0fa", "#fff0b3", "#d1f0d9", "#fad6e3", "#e6e8ed"];
  const mask = BigInt("18446744073709551615");
  const hash = new TextEncoder().encode(id).reduce(
    (value, byte) => (value * BigInt(33) + BigInt(byte)) & mask,
    BigInt(5381),
  );
  const color = colors[Number(hash % BigInt(colors.length))];

  return (
    <button type="button" onClick={onOpen} style={{ backgroundColor: color }}
      className="min-h-40 w-full rounded-2xl p-6 text-left text-[#181a20] shadow-sm transition-shadow hover:shadow-md focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#3949db]">
      <h2 className="text-xl font-bold">{title}</h2>
      <p className="mt-5 whitespace-pre-wrap text-base leading-6">{preview}</p>
    </button>
  );
}
