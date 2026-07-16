import { NoteDetailClient } from "@/features/notes/note-detail-client";

export default async function NoteDetailPage({ params }: { params: Promise<{ noteId: string }> }) {
  const { noteId } = await params;
  return <NoteDetailClient noteId={Number(noteId)} />;
}
