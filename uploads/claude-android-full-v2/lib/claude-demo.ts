export type MessageRole = "user" | "assistant";

export type ChatMessage = {
  id: string;
  role: MessageRole;
  text: string;
  createdAt: number;
};

export type Conversation = {
  id: string;
  title: string;
  updatedAt: number;
  messages: ChatMessage[];
};

export type LocalProject = {
  id: string;
  name: string;
  instructions: string;
  createdAt: number;
};

export type ProjectDraft = Pick<LocalProject, "name" | "instructions">;

const now = Date.now();

export const DEMO_CONVERSATIONS: Conversation[] = [
  {
    id: "demo-writing",
    title: "Menyusun email yang lebih jelas",
    updatedAt: now - 1000 * 60 * 34,
    messages: [
      { id: "dw1", role: "user", text: "Bantu aku merapikan email untuk tim.", createdAt: now - 1000 * 60 * 35 },
      { id: "dw2", role: "assistant", text: "Tentu. Tempelkan drafnya dan beri tahu nada yang kamu inginkan—misalnya ringkas, hangat, atau lebih formal.", createdAt: now - 1000 * 60 * 34 },
    ],
  },
  {
    id: "demo-trip",
    title: "Rencana perjalanan akhir pekan",
    updatedAt: now - 1000 * 60 * 60 * 5,
    messages: [
      { id: "dt1", role: "user", text: "Buatkan daftar hal yang perlu disiapkan untuk akhir pekan.", createdAt: now - 1000 * 60 * 60 * 5 - 1000 },
      { id: "dt2", role: "assistant", text: "Mulai dari transportasi dan penginapan, lalu cek cuaca, dokumen, obat pribadi, pengisi daya, serta satu rencana cadangan. Sesuaikan daftar ini dengan tujuanmu.", createdAt: now - 1000 * 60 * 60 * 5 },
    ],
  },
  {
    id: "demo-ideas",
    title: "Ide untuk proyek baru",
    updatedAt: now - 1000 * 60 * 60 * 26,
    messages: [
      { id: "di1", role: "user", text: "Bantu pecah ide besar menjadi langkah kecil.", createdAt: now - 1000 * 60 * 60 * 26 - 1000 },
      { id: "di2", role: "assistant", text: "Kita bisa mulai dengan tujuan, siapa yang terbantu, versi paling kecil yang bisa diuji, lalu tiga langkah berikutnya. Ceritakan idenya dan kita susun bersama.", createdAt: now - 1000 * 60 * 60 * 26 },
    ],
  },
];

export const makeId = () => `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;

export function titleFromMessage(text: string) {
  const cleaned = text.trim().replace(/\s+/g, " ");
  if (!cleaned) return "Chat baru";
  return cleaned.length > 34 ? `${cleaned.slice(0, 34).trimEnd()}…` : cleaned;
}

export function localReply(prompt: string) {
  const text = prompt.toLocaleLowerCase();
  if (/^(halo|hai|hi|hello|pagi|siang|sore|malam)\b/.test(text)) {
    return "Halo! Senang bertemu denganmu. Apa yang ingin kamu kerjakan hari ini?";
  }
  if (text.includes("ringkas") || text.includes("rangkuman")) {
    return "Bisa. Tempelkan teks yang ingin diringkas, lalu sebutkan apakah kamu ingin versi satu paragraf, poin-poin utama, atau ringkasan yang lebih mendalam.";
  }
  if (text.includes("ide") || text.includes("brainstorm")) {
    return "Mari kita pecah jadi beberapa arah. Mulai dari tujuan, siapa yang ingin kamu bantu, dan batasan utamanya—setelah itu kita bisa menyusun opsi dan memilih yang paling menjanjikan.";
  }
  if (text.includes("kode") || text.includes("code") || text.includes("program")) {
    return "Aku bisa membantu menyusun pendekatan dan contoh kode dalam demo ini. Ceritakan bahasa pemrograman, hasil yang kamu inginkan, dan pesan kesalahan jika ada.";
  }
  return `Aku menangkap permintaanmu: “${prompt.trim()}”. Ini adalah prototipe offline, jadi balasan ini dibuat secara lokal dan belum menggunakan model AI atau layanan Claude.`;
}

export const CHAT_SUGGESTIONS = [
  { title: "Tulis", detail: "Buat atau poles tulisan", icon: "create-outline" as const },
  { title: "Belajar", detail: "Pahami topik baru", icon: "book-outline" as const },
  { title: "Buat kode", detail: "Rencanakan atau debug", icon: "code-slash-outline" as const },
  { title: "Curah ide", detail: "Jelajahi kemungkinan", icon: "bulb-outline" as const },
];
