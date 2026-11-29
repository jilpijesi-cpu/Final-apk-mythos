import { Ionicons } from "@expo/vector-icons";
import { useMemo, useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, TextInput, View } from "react-native";
import type { Conversation, LocalProject, ProjectDraft } from "@/lib/claude-demo";
import { C, IconButton, SearchField, type AppIconName } from "@/components/claude/primitives";
import { ApiKeyPanel } from "@/components/claude/ApiKeyPanel";

export type Section =
  | "history" | "search" | "projects" | "project" | "project-detail" | "artifacts" | "artifact-preview" | "code"
  | "settings" | "profile" | "voice" | "usage" | "connectors" | "privacy" | "memory"
  | "notifications" | "sharing" | "permissions" | "research" | "personalization" | "about" | "gallery"
  | "cowork" | "tasks" | "finance" | "health" | "apikey";

const sectionTitle: Record<Section, string> = {
  history: "Riwayat", search: "Cari", projects: "Proyek", project: "Proyek baru", "project-detail": "Detail proyek",
  artifacts: "Artefak", "artifact-preview": "Pratinjau artefak", code: "Claude Code", settings: "Setelan", profile: "Akun demo",
  voice: "Percakapan suara", usage: "Penggunaan", connectors: "Konektor", privacy: "Privasi", memory: "Memori",
  notifications: "Notifikasi", sharing: "Berbagi", permissions: "Izin alat", research: "Penelitian mendalam",
  cowork: "Cowork", tasks: "Tugas terjadwal", finance: "Keuangan", health: "Health Connect",
  personalization: "Personalisasi", about: "Tentang", gallery: "Galeri artefak", apikey: "Kunci API",
};

export function PanelHeader({ title, onBack, right }: { title: string; onBack: () => void; right?: React.ReactNode }) {
  return (
    <View style={styles.header}>
      <IconButton name="chevron-back" onPress={onBack} accessibilityLabel="Kembali" />
      <Text numberOfLines={1} style={styles.headerTitle}>{title}</Text>
      <View style={{ minWidth: 40, alignItems: "flex-end" }}>{right}</View>
    </View>
  );
}

export function FeaturePanel({
  section,
  conversations,
  projects,
  selectedProject,
  onBack,
  onOpenConversation,
  onOpenProject,
  onNavigate,
  onCreateProject,
  onSaveProject,
  onToast,
}: {
  section: Section;
  conversations: Conversation[];
  projects: LocalProject[];
  selectedProject: LocalProject | null;
  onBack: () => void;
  onOpenConversation: (id: string) => void;
  onOpenProject: (project: LocalProject | null) => void;
  onNavigate: (section: Section) => void;
  onCreateProject: () => void;
  onSaveProject: (draft: ProjectDraft) => void;
  onToast: (message: string) => void;
}) {
  const [query, setQuery] = useState("");
  const title = sectionTitle[section];
  const filtered = useMemo(() => {
    const q = query.trim().toLocaleLowerCase();
    return q ? conversations.filter((item) => item.title.toLocaleLowerCase().includes(q) || item.messages.some((m) => m.text.toLocaleLowerCase().includes(q))) : conversations;
  }, [conversations, query]);

  return (
    <View style={styles.root}>
      <PanelHeader title={title} onBack={section === "project-detail" ? () => onNavigate("projects") : onBack} right={section === "projects" ? <IconButton name="add" onPress={onCreateProject} accessibilityLabel="Buat proyek" /> : undefined} />
      {section === "history" || section === "search" ? (
        <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
          {section === "search" && <SearchField value={query} onChange={setQuery} placeholder="Cari chat" />}
          <Text style={styles.eyebrow}>{section === "history" ? "TERBARU" : `${filtered.length} HASIL`}</Text>
          {filtered.length ? filtered.map((item) => <ConversationRow key={item.id} item={item} onPress={() => onOpenConversation(item.id)} />) : <EmptyState icon="search-outline" title="Tidak ada hasil" detail="Coba kata kunci lain atau mulai chat baru." />}
        </ScrollView>
      ) : null}
      {section === "projects" ? <ProjectsContent projects={projects} onOpen={onOpenProject} onCreate={onCreateProject} onToast={onToast} /> : null}
      {section === "project" ? <ProjectCreate onBack={() => onNavigate("projects")} onCreate={onSaveProject} /> : null}
      {section === "project-detail" ? <ProjectDetailContent project={selectedProject} onToast={onToast} /> : null}
      {section === "artifacts" || section === "gallery" ? <ArtifactsContent onOpen={() => onNavigate("artifact-preview")} onToast={onToast} /> : null}
      {section === "artifact-preview" ? <ArtifactPreviewContent onToast={onToast} /> : null}
      {section === "code" ? <CodeContent onToast={onToast} onNavigate={onNavigate} /> : null}
      {section === "settings" ? <SettingsContent onNavigate={onNavigate} onToast={onToast} /> : null}
      {section === "profile" ? <ProfileContent onNavigate={onNavigate} onToast={onToast} /> : null}
      {section === "voice" ? <VoiceContent onToast={onToast} /> : null}
      {section === "usage" ? <UsageContent onToast={onToast} /> : null}
      {section === "connectors" ? <ConnectorsContent onToast={onToast} onNavigate={onNavigate} /> : null}
      {section === "privacy" ? <PrivacyContent onToast={onToast} onNavigate={onNavigate} /> : null}
      {section === "memory" ? <MemoryContent onToast={onToast} /> : null}
      {section === "notifications" ? <NotificationsContent onToast={onToast} /> : null}
      {section === "sharing" ? <SharingContent onToast={onToast} /> : null}
      {section === "permissions" ? <PermissionsContent onToast={onToast} /> : null}
      {section === "research" ? <ResearchContent onToast={onToast} /> : null}
      {section === "cowork" ? <CoworkContent onToast={onToast} onNavigate={onNavigate} /> : null}
      {section === "tasks" ? <TasksContent onToast={onToast} /> : null}
      {section === "finance" ? <FinanceContent onToast={onToast} /> : null}
      {section === "health" ? <HealthContent onToast={onToast} /> : null}
      {section === "personalization" ? <PersonalizationContent onToast={onToast} /> : null}
      {section === "apikey" ? <ApiKeyPanel onToast={onToast} /> : null}
      {section === "about" ? <AboutContent onNavigate={onNavigate} /> : null}
    </View>
  );
}

function ConversationRow({ item, onPress }: { item: Conversation; onPress: () => void }) {
  const excerpt = item.messages[item.messages.length - 1]?.text ?? "Percakapan lokal";
  return (
    <Pressable onPress={onPress} style={({ pressed }) => [styles.conversationRow, pressed && { backgroundColor: C.faint }]}>
      <View style={styles.rowIcon}><Ionicons name="chatbubble-outline" size={18} color={C.secondary} /></View>
      <View style={{ flex: 1 }}><Text numberOfLines={1} style={styles.rowTitle}>{item.title}</Text><Text numberOfLines={1} style={styles.rowDetail}>{excerpt}</Text></View>
      <Ionicons name="chevron-forward" size={16} color={C.muted} />
    </Pressable>
  );
}

function ProjectsContent({ projects: localProjects, onOpen, onCreate, onToast }: { projects: LocalProject[]; onOpen: (project: LocalProject | null) => void; onCreate: () => void; onToast: (message: string) => void }) {
  const projects = [
    { title: "Ruang kerja", description: "Konteks dan chat untuk satu tujuan", icon: "folder-open-outline" as const, color: "#7B735F" },
    { title: "Belajar bahasa", description: "Catatan dan rencana belajar", icon: "language-outline" as const, color: "#6E8072" },
    { title: "Ide kreatif", description: "Draf, referensi, dan eksplorasi", icon: "color-wand-outline" as const, color: "#A76A54" },
  ];
  return (
    <ScrollView contentContainerStyle={styles.content}>
      <Text style={styles.pageTitle}>Simpan konteks untuk pekerjaanmu</Text>
      <Text style={styles.pageIntro}>Kelompokkan percakapan dan bahan proyek. Semua konten di sini tersimpan lokal dalam demo.</Text>
      <Pressable onPress={onCreate} style={styles.primaryButton}><Ionicons name="add" size={19} color={C.white} /><Text style={styles.primaryButtonText}>Buat proyek</Text></Pressable>
      <Text style={styles.eyebrow}>CONTOH PROYEK</Text>
      {localProjects.map((project) => <Pressable key={project.id} onPress={() => onOpen(project)} style={styles.projectCard}>
        <View style={[styles.projectIcon, { backgroundColor: "#E9DED3" }]}><Ionicons name="folder-open-outline" size={21} color={C.terracottaDark} /></View>
        <View style={{ flex: 1 }}><Text style={styles.rowTitle}>{project.name}</Text><Text style={styles.rowDetail}>{project.instructions ? "Instruksi khusus tersimpan" : "Proyek demo lokal"}</Text></View>
        <Ionicons name="ellipsis-horizontal" size={19} color={C.secondary} onPress={() => onToast("Menu proyek demo")} />
      </Pressable>)}
      {projects.map((project) => <Pressable key={project.title} onPress={() => onOpen(null)} style={styles.projectCard}>
        <View style={[styles.projectIcon, { backgroundColor: `${project.color}18` }]}><Ionicons name={project.icon} size={21} color={project.color} /></View>
        <View style={{ flex: 1 }}><Text style={styles.rowTitle}>{project.title}</Text><Text style={styles.rowDetail}>{project.description}</Text></View>
        <Ionicons name="ellipsis-horizontal" size={19} color={C.secondary} onPress={() => onToast("Menu proyek demo")} />
      </Pressable>)}
    </ScrollView>
  );
}

function ProjectCreate({ onBack, onCreate }: { onBack: () => void; onCreate: (draft: ProjectDraft) => void }) {
  const [name, setName] = useState("");
  const [instructions, setInstructions] = useState("");
  return (
    <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
      <Text style={styles.pageTitle}>Proyek baru</Text>
      <Text style={styles.fieldLabel}>Nama proyek</Text>
      <TextInput value={name} onChangeText={setName} placeholder="Mis. Rencana belajar" placeholderTextColor={C.muted} style={styles.textField} />
      <Text style={styles.fieldLabel}>Instruksi khusus</Text>
      <TextInput value={instructions} onChangeText={setInstructions} placeholder="Tambahkan konteks atau panduan untuk proyek ini" placeholderTextColor={C.muted} multiline style={[styles.textField, { minHeight: 120, textAlignVertical: "top" }]} />
      <Text style={styles.note}>Penyimpanan proyek belum terhubung ke layanan akun. Ini hanya formulir demo lokal.</Text>
      <Pressable onPress={() => { if (!name.trim()) return; onCreate({ name: name.trim(), instructions: instructions.trim() }); onBack(); }} style={[styles.primaryButton, !name.trim() && { opacity: 0.5 }]}><Text style={styles.primaryButtonText}>Buat proyek</Text></Pressable>
    </ScrollView>
  );
}

function ArtifactsContent({ onOpen, onToast }: { onOpen: () => void; onToast: (message: string) => void }) {
  const artifacts = [
    { title: "Rencana mingguan", kind: "Dokumen", icon: "document-text-outline" as const, tone: "#DCE7DD" },
    { title: "Ruang ide", kind: "Artefak interaktif", icon: "apps-outline" as const, tone: "#E9DED3" },
    { title: "Cuplikan kode", kind: "Kode", icon: "code-slash-outline" as const, tone: "#DDE4E9" },
  ];
  return (
    <ScrollView contentContainerStyle={styles.content}>
      <Text style={styles.pageTitle}>Kumpulan hasil kerja</Text>
      <Text style={styles.pageIntro}>Artefak, dokumen, dan kode yang dibuat dalam percakapanmu.</Text>
      <View style={styles.filterRow}><FilterChip label="Semua" selected /><FilterChip label="Dokumen" /><FilterChip label="Kode" /></View>
      <View style={styles.artifactGrid}>{artifacts.map((item) => <Pressable key={item.title} onPress={onOpen} style={styles.artifactCard}>
        <View style={[styles.artifactPreview, { backgroundColor: item.tone }]}><Ionicons name={item.icon} size={30} color={C.secondary} /></View>
        <Text numberOfLines={1} style={styles.rowTitle}>{item.title}</Text><Text style={styles.rowDetail}>{item.kind}</Text>
      </Pressable>)}</View>
      <Pressable onPress={() => onToast("Artefak baru akan dibuat di percakapan demo")} style={styles.secondaryButton}><Ionicons name="add" size={18} color={C.ink} /><Text style={styles.secondaryButtonText}>Buat artefak</Text></Pressable>
    </ScrollView>
  );
}

function FilterChip({ label, selected = false }: { label: string; selected?: boolean }) {
  return <View style={[styles.filterChip, selected && styles.filterChipSelected]}><Text style={[styles.filterText, selected && styles.filterTextSelected]}>{label}</Text></View>;
}

function CodeContent({ onToast, onNavigate }: { onToast: (message: string) => void; onNavigate: (section: Section) => void }) {
  return (
    <ScrollView contentContainerStyle={styles.content}>
      <View style={styles.codeHero}><View style={styles.codeMark}><Ionicons name="code-slash" size={26} color={C.ink} /></View><Text style={styles.pageTitle}>Bekerja dengan Claude Code</Text><Text style={styles.pageIntro}>Mulai sesi coding, lihat proyek, dan lanjutkan tugas dari satu tempat.</Text><Pressable onPress={() => onToast("Sesi Claude Code hanya simulasi lokal")} style={styles.primaryButton}><Ionicons name="add" size={19} color={C.white} /><Text style={styles.primaryButtonText}>Mulai sesi baru</Text></Pressable></View>
      <Text style={styles.eyebrow}>MENU</Text>
      <PanelRow icon="folder-outline" title="Proyek kode" detail="Repositori dan sesi" onPress={() => onToast("Daftar proyek kode demo")} />
      <PanelRow icon="time-outline" title="Sesi terbaru" detail="Lanjutkan percakapan kode" onPress={() => onToast("Belum ada sesi kode lokal")} />
      <PanelRow icon="git-branch-outline" title="Hubungkan GitHub" detail="Tidak aktif pada prototipe ini" onPress={() => onToast("Konektor eksternal tidak diaktifkan")} />
      <View style={styles.warningCard}><Ionicons name="information-circle-outline" size={19} color={C.terracotta} /><Text style={styles.note}>Layanan Claude Code, repo, dan sesi jarak jauh tidak terhubung di demo ini.</Text></View>
      <Pressable onPress={() => onNavigate("usage")} style={styles.secondaryButton}><Text style={styles.secondaryButtonText}>Lihat penggunaan</Text></Pressable>
    </ScrollView>
  );
}

function SettingsContent({ onNavigate, onToast }: { onNavigate: (section: Section) => void; onToast: (message: string) => void }) {
  const groups: { heading: string; rows: { icon: AppIconName; title: string; detail: string; route?: Section }[] }[] = [
    { heading: "MODEL AI", rows: [{ icon: "key-outline", title: "Kunci API", detail: "Penyedia terdeteksi otomatis", route: "apikey" }] },
    { heading: "AKUN", rows: [{ icon: "person-circle-outline", title: "Profil", detail: "Akun demo", route: "profile" }, { icon: "card-outline", title: "Paket dan penggunaan", detail: "Pratinjau lokal", route: "usage" }] },
    { heading: "PREFERENSI", rows: [{ icon: "color-palette-outline", title: "Tampilan", detail: "Tema terang" }, { icon: "chatbox-ellipses-outline", title: "Gaya respons", detail: "Personalisasi Claude", route: "personalization" }, { icon: "volume-high-outline", title: "Suara", detail: "Bahasa dan preferensi", route: "voice" }, { icon: "notifications-outline", title: "Notifikasi", detail: "Pengaturan perangkat", route: "notifications" }] },
    { heading: "FITUR", rows: [{ icon: "extension-puzzle-outline", title: "Konektor", detail: "Aplikasi dan sumber data", route: "connectors" }, { icon: "calendar-outline", title: "Tugas terjadwal", detail: "Otomatisasi dan rutinitas", route: "tasks" }, { icon: "briefcase-outline", title: "Cowork", detail: "Ruang kerja dan tugas", route: "cowork" }, { icon: "book-outline", title: "Memori", detail: "Preferensi yang disimpan", route: "memory" }, { icon: "lock-closed-outline", title: "Privasi", detail: "Data dan perlindungan", route: "privacy" }, { icon: "share-social-outline", title: "Berbagi", detail: "Tautan dan percakapan", route: "sharing" }, { icon: "information-circle-outline", title: "Tentang", detail: "Versi demo", route: "about" }] },
  ];
  return <ScrollView contentContainerStyle={styles.content}>{groups.map((group) => <View key={group.heading} style={styles.settingGroup}><Text style={styles.eyebrow}>{group.heading}</Text>{group.rows.map((row) => <PanelRow key={row.title} icon={row.icon} title={row.title} detail={row.detail} onPress={() => row.route ? onNavigate(row.route) : onToast(`${row.title} — opsi demo`)} />)}</View>)}</ScrollView>;
}

function ProfileContent({ onNavigate, onToast }: { onNavigate: (section: Section) => void; onToast: (message: string) => void }) {
  return <ScrollView contentContainerStyle={styles.content}>
    <View style={styles.profileHero}><View style={styles.largeAvatar}><Text style={styles.largeAvatarText}>K</Text></View><Text style={styles.pageTitle}>Akun demo</Text><Text style={styles.pageIntro}>Pratinjau lokal · tidak ada akun yang masuk</Text></View>
    <PanelRow icon="person-outline" title="Profil" detail="Nama dan preferensi" onPress={() => onToast("Profil hanya contoh lokal")} />
    <PanelRow icon="card-outline" title="Paket" detail="Tidak ada langganan aktif" onPress={() => onNavigate("usage")} />
    <PanelRow icon="settings-outline" title="Setelan" detail="Preferensi aplikasi" onPress={() => onNavigate("settings")} />
    <View style={styles.warningCard}><Ionicons name="information-circle-outline" size={19} color={C.terracotta} /><Text style={styles.note}>Demo ini tidak meminta atau menyimpan kata sandi, token, maupun kredensial Claude.</Text></View>
  </ScrollView>;
}

function VoiceContent({ onToast }: { onToast: (message: string) => void }) {
  const [active, setActive] = useState(false);
  return <View style={[styles.content, { alignItems: "center", justifyContent: "center", flex: 1 }]}>
    <View style={styles.voiceHalo}><Ionicons name={active ? "radio" : "mic-outline"} size={42} color={C.terracotta} /></View>
    <Text style={[styles.pageTitle, { textAlign: "center" }]}>{active ? "Mode suara demo aktif" : "Percakapan suara"}</Text>
    <Text style={[styles.pageIntro, { textAlign: "center", maxWidth: 290 }]}>Tampilan mode suara dapat dipratinjau. Audio dan mikrofon tidak diaktifkan dalam prototipe ini.</Text>
    <Pressable onPress={() => { setActive((v) => !v); onToast(active ? "Mode suara dihentikan" : "Mode suara simulasi dimulai"); }} style={[styles.primaryButton, { marginTop: 16 }]}><Ionicons name={active ? "stop" : "mic"} size={18} color={C.white} /><Text style={styles.primaryButtonText}>{active ? "Selesai" : "Mulai demo"}</Text></Pressable>
  </View>;
}

function UsageContent({ onToast }: { onToast: (message: string) => void }) {
  return <ScrollView contentContainerStyle={styles.content}>
    <Text style={styles.pageTitle}>Penggunaan</Text><Text style={styles.pageIntro}>Ringkasan ini hanya contoh visual. Tidak ada kuota akun yang dibaca.</Text>
    <View style={styles.usageCard}><View style={styles.usageCardTop}><Text style={styles.rowTitle}>Chat</Text><Text style={styles.usageValue}>Demo</Text></View><View style={styles.progressTrack}><View style={[styles.progressValue, { width: "26%" }]} /></View><Text style={styles.rowDetail}>Percakapan di perangkat ini</Text></View>
    <View style={styles.usageCard}><View style={styles.usageCardTop}><Text style={styles.rowTitle}>Claude Code</Text><Text style={styles.usageValue}>—</Text></View><View style={styles.progressTrack}><View style={[styles.progressValue, { width: "0%" }]} /></View><Text style={styles.rowDetail}>Data penggunaan tidak terhubung</Text></View>
    <PanelRow icon="star-outline" title="Paket dan manfaat" detail="Informasi langganan tidak tersedia" onPress={() => onToast("Pembelian dinonaktifkan untuk demo")} />
  </ScrollView>;
}

function ConnectorsContent({ onToast, onNavigate }: { onToast: (message: string) => void; onNavigate: (section: Section) => void }) {
  const items = [
    { icon: "globe-outline" as const, title: "Penelusuran web", detail: "Cari informasi online" },
    { icon: "logo-google" as const, title: "Google Drive", detail: "File dan dokumen" },
    { icon: "calendar-outline" as const, title: "Kalender", detail: "Jadwal dan acara" },
    { icon: "heart-outline" as const, title: "Health Connect", detail: "Data kesehatan", route: "health" as const },
    { icon: "card-outline" as const, title: "Keuangan", detail: "Akun dan transaksi", route: "finance" as const },
    { icon: "extension-puzzle-outline" as const, title: "Konektor khusus", detail: "Sumber tambahan" },
  ];
  return <ScrollView contentContainerStyle={styles.content}><Text style={styles.pageTitle}>Hubungkan alat</Text><Text style={styles.pageIntro}>Konektor berikut ditampilkan sebagai contoh. Tidak ada akun pihak ketiga yang dihubungkan.</Text>{items.map((i) => <PanelRow key={i.title} icon={i.icon} title={i.title} detail={i.detail} onPress={() => i.route ? onNavigate(i.route) : onToast(`${i.title}: koneksi nonaktif pada demo`)} trailing={<Text style={styles.connectLabel}>Hubungkan</Text>} />)}<PanelRow icon="shield-checkmark-outline" title="Izin alat" detail="Tinjau tindakan yang dapat dilakukan" onPress={() => onNavigate("permissions")} /></ScrollView>;
}

function PrivacyContent({ onToast, onNavigate }: { onToast: (message: string) => void; onNavigate: (section: Section) => void }) {
  return <ScrollView contentContainerStyle={styles.content}><Text style={styles.pageTitle}>Privasi</Text><Text style={styles.pageIntro}>Kontrol contoh untuk membantu menjelajahi bentuk halaman privasi.</Text><PanelRow icon="book-outline" title="Memori" detail="Preferensi dan informasi tersimpan" onPress={() => onNavigate("memory")} /><PanelRow icon="eye-off-outline" title="Chat rahasia" detail="Percakapan sementara" onPress={() => onToast("Mode chat rahasia belum disimpan")} /><PanelRow icon="share-social-outline" title="Tautan bersama" detail="Kelola percakapan yang dibagikan" onPress={() => onNavigate("sharing")} /><View style={styles.warningCard}><Ionicons name="shield-checkmark-outline" size={19} color={C.green} /><Text style={styles.note}>Pesan pada prototipe ini hanya disimpan di penyimpanan lokal aplikasi.</Text></View></ScrollView>;
}

function PersonalizationContent({ onToast }: { onToast: (message: string) => void }) {
  return <ScrollView contentContainerStyle={styles.content}><Text style={styles.pageTitle}>Personalisasi</Text><Text style={styles.pageIntro}>Atur cara demo merespons. Pilihan ini hanya mengubah tampilan lokal.</Text><PanelRow icon="chatbubble-ellipses-outline" title="Gaya respons" detail="Seimbang" onPress={() => onToast("Gaya respons: seimbang")} /><PanelRow icon="create-outline" title="Instruksi khusus" detail="Tambahkan preferensi" onPress={() => onToast("Instruksi khusus belum disimpan")} /><PanelRow icon="person-outline" title="Tentang saya" detail="Konteks untuk percakapan" onPress={() => onToast("Profil personalisasi demo")} /></ScrollView>;
}

function AboutContent({ onNavigate }: { onNavigate: (section: Section) => void }) {
  return <View style={[styles.content, { alignItems: "center", paddingTop: 42 }]}><View style={styles.aboutMark}><Ionicons name="sparkles" size={31} color={C.terracotta} /></View><Text style={[styles.pageTitle, { marginTop: 14 }]}>Claude · Pratinjau UI</Text><Text style={[styles.pageIntro, { textAlign: "center", maxWidth: 290 }]}>Rekonstruksi lokal berdasarkan struktur dan aset APK Android yang diberikan. Bukan aplikasi resmi dan tidak terhubung ke layanan Anthropic.</Text><Text style={styles.versionLabel}>Sumber referensi APK · 1.261120.19</Text><Pressable onPress={() => onNavigate("privacy")} style={styles.secondaryButton}><Text style={styles.secondaryButtonText}>Privasi pada demo</Text></Pressable></View>;
}

function ProjectDetailContent({ project, onToast }: { project: LocalProject | null; onToast: (message: string) => void }) {
  return <ScrollView contentContainerStyle={styles.content}>
    <View style={styles.projectDetailHero}><View style={[styles.projectIcon, { backgroundColor: "#E9DED3" }]}><Ionicons name="folder-open-outline" size={23} color={C.terracottaDark} /></View><Text style={styles.pageTitle}>{project?.name ?? "Ruang kerja"}</Text><Text style={styles.pageIntro}>Konteks dan chat untuk satu tujuan. Konten ini hanya contoh lokal.</Text></View>
    <PanelRow icon="chatbubble-outline" title="Chat proyek" detail="Mulai percakapan dalam konteks ini" onPress={() => onToast("Chat proyek belum disimpan")} />
    <PanelRow icon="document-outline" title="Pengetahuan proyek" detail="Tambahkan file atau catatan" onPress={() => onToast("File proyek tidak diaktifkan")} />
    {project?.instructions ? <View style={styles.memoryCard}><Text style={styles.eyebrow}>INSTRUKSI KHUSUS</Text><Text style={styles.rowDetail}>{project.instructions}</Text></View> : <PanelRow icon="create-outline" title="Instruksi khusus" detail="Belum ada instruksi khusus" onPress={() => onToast("Tambahkan instruksi saat membuat proyek")} />}
    <PanelRow icon="people-outline" title="Bagikan proyek" detail="Undang anggota" onPress={() => onToast("Berbagi proyek dinonaktifkan")} />
  </ScrollView>;
}

function ArtifactPreviewContent({ onToast }: { onToast: (message: string) => void }) {
  return <ScrollView contentContainerStyle={styles.content}>
    <View style={styles.artifactToolbar}><Text style={styles.rowDetail}>Dokumen · dibuat dalam chat demo</Text><IconButton name="ellipsis-horizontal" onPress={() => onToast("Opsi artefak demo")} accessibilityLabel="Opsi artefak" /></View>
    <View style={styles.artifactDocument}><Text style={styles.artifactKicker}>CATATAN</Text><Text style={styles.artifactTitle}>Rencana mingguan</Text><Text style={styles.artifactBody}>Fokus minggu ini</Text><Text style={styles.artifactBody}>• Pilih satu prioritas utama{ "\n" }• Bagi pekerjaan menjadi langkah kecil{ "\n" }• Sisihkan waktu untuk meninjau hasil</Text><View style={styles.artifactRule} /><Text style={styles.artifactBody}>Artefak pratinjau ini memperlihatkan panel dokumen. Membuat, mengedit, dan menyinkronkan artefak belum diaktifkan.</Text></View>
    <Pressable onPress={() => onToast("Salin artefak demo")} style={styles.secondaryButton}><Ionicons name="copy-outline" size={16} color={C.ink} /><Text style={styles.secondaryButtonText}>Salin teks</Text></Pressable>
  </ScrollView>;
}

function MemoryContent({ onToast }: { onToast: (message: string) => void }) {
  const [enabled, setEnabled] = useState(true);
  return <ScrollView contentContainerStyle={styles.content}>
    <Text style={styles.pageTitle}>Memori</Text><Text style={styles.pageIntro}>Preferensi contoh yang dapat dilihat Claude. Tidak ada profil akun yang disinkronkan.</Text>
    <ToggleRow icon="book-outline" title="Gunakan memori" detail="Izinkan demo menyimpan preferensi lokal" value={enabled} onChange={() => { setEnabled((v) => !v); onToast(enabled ? "Memori demo dimatikan" : "Memori demo dinyalakan"); }} />
    <View style={styles.memoryCard}><Text style={styles.eyebrow}>PREFERENSI TERSIMPAN</Text><Text style={styles.rowTitle}>{enabled ? "Belum ada memori" : "Memori dimatikan"}</Text><Text style={styles.rowDetail}>{enabled ? "Memori akan muncul di sini saat ditambahkan dalam demo." : "Aktifkan kembali untuk menyimpan preferensi lokal."}</Text></View>
    <PanelRow icon="trash-outline" title="Hapus memori" detail="Kosongkan data contoh" onPress={() => onToast("Memori demo sudah kosong")} />
  </ScrollView>;
}

function NotificationsContent({ onToast }: { onToast: (message: string) => void }) {
  const [enabled, setEnabled] = useState(false);
  return <ScrollView contentContainerStyle={styles.content}>
    <Text style={styles.pageTitle}>Notifikasi</Text><Text style={styles.pageIntro}>Atur contoh notifikasi dan aktivitas. Izin perangkat tidak diminta.</Text>
    <ToggleRow icon="notifications-outline" title="Notifikasi aplikasi" detail="Pengaturan lokal untuk pratinjau" value={enabled} onChange={() => { setEnabled((v) => !v); onToast(enabled ? "Notifikasi demo dimatikan" : "Notifikasi demo dinyalakan"); }} />
    <PanelRow icon="mail-outline" title="Email" detail="Tidak ada alamat email yang terhubung" onPress={() => onToast("Email tidak aktif pada demo")} />
  </ScrollView>;
}

function SharingContent({ onToast }: { onToast: (message: string) => void }) {
  return <ScrollView contentContainerStyle={styles.content}>
    <Text style={styles.pageTitle}>Berbagi</Text><Text style={styles.pageIntro}>Kelola tautan chat, artefak, dan proyek yang dibagikan.</Text>
    <EmptyState icon="share-social-outline" title="Belum ada tautan bersama" detail="Tautan yang dibuat di percakapan akan muncul di sini." />
    <PanelRow icon="link-outline" title="Buat tautan demo" detail="Tidak akan dipublikasikan" onPress={() => onToast("Tautan berbagi tidak dibuat dalam demo")} />
  </ScrollView>;
}

function PermissionsContent({ onToast }: { onToast: (message: string) => void }) {
  return <ScrollView contentContainerStyle={styles.content}>
    <Text style={styles.pageTitle}>Izin alat</Text><Text style={styles.pageIntro}>Lihat dan tinjau izin contoh sebelum tindakan alat.</Text>
    <PanelRow icon="globe-outline" title="Penelusuran web" detail="Tidak meminta izin jaringan" onPress={() => onToast("Penelusuran web nonaktif")} />
    <PanelRow icon="folder-outline" title="Akses file" detail="Pemilih file tidak diaktifkan" onPress={() => onToast("Akses file nonaktif")} />
    <PanelRow icon="mic-outline" title="Mikrofon" detail="Audio tidak direkam" onPress={() => onToast("Mikrofon tidak diminta")} />
    <View style={styles.warningCard}><Ionicons name="shield-checkmark-outline" size={19} color={C.green} /><Text style={styles.note}>Semua alat jaringan dan izin perangkat dinonaktifkan pada build demo.</Text></View>
  </ScrollView>;
}

function ResearchContent({ onToast }: { onToast: (message: string) => void }) {
  const [topic, setTopic] = useState("");
  return <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
    <View style={styles.researchMark}><Ionicons name="globe-outline" size={22} color={C.terracotta} /></View>
    <Text style={styles.pageTitle}>Penelitian mendalam</Text><Text style={styles.pageIntro}>Telusuri topik dari berbagai sumber, bandingkan pilihan dan susun laporan dengan rujukan.</Text>
    <TextInput value={topic} onChangeText={setTopic} placeholder="Apa yang ingin kamu teliti?" placeholderTextColor={C.muted} style={[styles.textField, { minHeight: 58 }]} />
    <Pressable onPress={() => onToast(topic.trim() ? "Penelitian tidak terhubung ke web pada demo" : "Masukkan topik terlebih dahulu")} style={[styles.primaryButton, { opacity: topic.trim() ? 1 : 0.6 }]}><Ionicons name="arrow-forward" size={17} color={C.white} /><Text style={styles.primaryButtonText}>Mulai penelitian</Text></Pressable>
    <View style={styles.warningCard}><Ionicons name="information-circle-outline" size={19} color={C.terracotta} /><Text style={styles.note}>Laporan dengan kutipan membutuhkan layanan jaringan dan tidak dibuat di prototipe lokal ini.</Text></View>
  </ScrollView>;
}

function ToggleRow({ icon, title, detail, value, onChange }: { icon: AppIconName; title: string; detail: string; value: boolean; onChange: () => void }) {
  return <Pressable onPress={onChange} style={styles.toggleRow}>
    <View style={styles.rowIcon}><Ionicons name={icon} size={19} color={C.secondary} /></View><View style={{ flex: 1 }}><Text style={styles.rowTitle}>{title}</Text><Text style={styles.rowDetail}>{detail}</Text></View>
    <View style={[styles.toggleTrack, value && styles.toggleTrackOn]}><View style={[styles.toggleThumb, value && styles.toggleThumbOn]} /></View>
  </Pressable>;
}

function CoworkContent({ onToast, onNavigate }: { onToast: (message: string) => void; onNavigate: (section: Section) => void }) {
  return <ScrollView contentContainerStyle={styles.content}>
    <View style={styles.codeHero}><View style={styles.codeMark}><Ionicons name="briefcase-outline" size={25} color={C.ink} /></View><Text style={styles.pageTitle}>Cowork</Text><Text style={styles.pageIntro}>Kelola tugas dan pekerjaan jangka panjang bersama Claude.</Text><Pressable onPress={() => onToast("Ruang Cowork hanya pratinjau lokal")} style={styles.primaryButton}><Ionicons name="add" size={19} color={C.white} /><Text style={styles.primaryButtonText}>Mulai tugas</Text></Pressable></View>
    <Text style={styles.eyebrow}>RUANG KERJA</Text>
    <PanelRow icon="time-outline" title="Tugas terbaru" detail="Lanjutkan pekerjaan yang sedang berjalan" onPress={() => onToast("Belum ada tugas Cowork lokal")} />
    <PanelRow icon="calendar-outline" title="Tugas terjadwal" detail="Lihat rutinitas otomatis" onPress={() => onNavigate("tasks")} />
    <PanelRow icon="folder-outline" title="Proyek" detail="Konteks dan dokumen" onPress={() => onNavigate("projects")} />
  </ScrollView>;
}

function TasksContent({ onToast }: { onToast: (message: string) => void }) {
  return <ScrollView contentContainerStyle={styles.content}>
    <Text style={styles.pageTitle}>Tugas terjadwal</Text><Text style={styles.pageIntro}>Rutinitas dan tugas yang berjalan pada waktu tertentu.</Text>
    <EmptyState icon="calendar-outline" title="Belum ada tugas terjadwal" detail="Buat tugas untuk mengulang pekerjaan atau menerima pembaruan." />
    <Pressable onPress={() => onToast("Penjadwalan tidak diaktifkan pada prototipe")} style={styles.primaryButton}><Ionicons name="add" size={19} color={C.white} /><Text style={styles.primaryButtonText}>Buat tugas</Text></Pressable>
    <View style={styles.warningCard}><Ionicons name="information-circle-outline" size={19} color={C.terracotta} /><Text style={styles.note}>Jadwal hanya ditampilkan sebagai UI. Tidak ada proses otomatis berjalan.</Text></View>
  </ScrollView>;
}

function FinanceContent({ onToast }: { onToast: (message: string) => void }) {
  return <ScrollView contentContainerStyle={styles.content}>
    <View style={styles.researchMark}><Ionicons name="card-outline" size={22} color={C.terracotta} /></View>
    <Text style={styles.pageTitle}>Data keuangan</Text><Text style={styles.pageIntro}>Tampilan contoh untuk akun dan informasi keuangan yang dibagikan melalui konektor.</Text>
    <View style={styles.memoryCard}><Text style={styles.eyebrow}>AKUN TERHUBUNG</Text><Text style={styles.rowTitle}>Belum ada akun</Text><Text style={styles.rowDetail}>Tidak ada lembaga atau transaksi yang terhubung.</Text></View>
    <Pressable onPress={() => onToast("Koneksi finansial dinonaktifkan; tidak ada kredensial yang diminta")} style={styles.primaryButton}><Ionicons name="link-outline" size={17} color={C.white} /><Text style={styles.primaryButtonText}>Hubungkan akun</Text></Pressable>
    <View style={styles.warningCard}><Ionicons name="shield-checkmark-outline" size={19} color={C.green} /><Text style={styles.note}>Demo tidak memulai alur Plaid atau membaca data keuangan.</Text></View>
  </ScrollView>;
}

function HealthContent({ onToast }: { onToast: (message: string) => void }) {
  return <ScrollView contentContainerStyle={styles.content}>
    <View style={styles.researchMark}><Ionicons name="heart-outline" size={22} color={C.terracotta} /></View>
    <Text style={styles.pageTitle}>Health Connect</Text><Text style={styles.pageIntro}>Tinjau jenis informasi kesehatan yang dapat dibagikan ke percakapan.</Text>
    {["Langkah dan aktivitas", "Tidur", "Detak jantung", "Nutrisi dan hidrasi"].map((label) => <PanelRow key={label} icon="pulse-outline" title={label} detail="Tidak tersambung pada demo" onPress={() => onToast(`${label}: tidak ada data yang dibaca`)} trailing={<Ionicons name="lock-closed-outline" size={16} color={C.muted} />} />)}
    <View style={styles.warningCard}><Ionicons name="shield-checkmark-outline" size={19} color={C.green} /><Text style={styles.note}>Aplikasi tidak meminta izin Health Connect atau mengambil data kesehatan.</Text></View>
  </ScrollView>;
}

function EmptyState({ icon, title, detail }: { icon: AppIconName; title: string; detail: string }) {
  return <View style={styles.emptyState}><Ionicons name={icon} size={30} color={C.muted} /><Text style={styles.emptyTitle}>{title}</Text><Text style={styles.emptyDetail}>{detail}</Text></View>;
}

function PanelRow({
  icon, title, detail, onPress, trailing,
}: { icon: AppIconName; title: string; detail?: string; onPress: () => void; trailing?: React.ReactNode }) {
  return <Pressable onPress={onPress} style={({ pressed }) => [styles.panelRow, pressed && { backgroundColor: C.faint }]}>
    <View style={styles.rowIcon}><Ionicons name={icon} size={19} color={C.secondary} /></View><View style={{ flex: 1 }}><Text style={styles.rowTitle}>{title}</Text>{detail ? <Text style={styles.rowDetail}>{detail}</Text> : null}</View>{trailing ?? <Ionicons name="chevron-forward" size={16} color={C.muted} />}
  </Pressable>;
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: C.paper },
  header: { height: 58, paddingHorizontal: 9, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: C.line, flexDirection: "row", alignItems: "center", gap: 4 },
  headerTitle: { flex: 1, textAlign: "center", color: C.ink, fontSize: 16, fontWeight: "600" },
  content: { padding: 17, paddingBottom: 35, gap: 10 },
  pageTitle: { color: C.ink, fontSize: 24, lineHeight: 30, fontWeight: "600", letterSpacing: -0.5, marginTop: 5 },
  pageIntro: { color: C.secondary, fontSize: 14, lineHeight: 21, marginTop: -2, marginBottom: 6 },
  eyebrow: { fontSize: 10, fontWeight: "700", color: C.muted, letterSpacing: 1.05, marginTop: 12, marginBottom: 4 },
  conversationRow: { minHeight: 63, flexDirection: "row", alignItems: "center", gap: 11, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: C.line, paddingVertical: 9, paddingHorizontal: 4, borderRadius: 9 },
  rowIcon: { width: 36, height: 36, borderRadius: 12, backgroundColor: C.faint, alignItems: "center", justifyContent: "center" },
  rowTitle: { color: C.ink, fontSize: 14, fontWeight: "600" },
  rowDetail: { color: C.secondary, fontSize: 12, lineHeight: 17, marginTop: 3 },
  emptyState: { alignItems: "center", paddingTop: 52, gap: 9 },
  emptyTitle: { color: C.ink, fontSize: 16, fontWeight: "600" },
  emptyDetail: { color: C.secondary, textAlign: "center", fontSize: 13, lineHeight: 19, maxWidth: 260 },
  primaryButton: { alignSelf: "flex-start", flexDirection: "row", alignItems: "center", gap: 7, minHeight: 43, paddingHorizontal: 16, borderRadius: 22, backgroundColor: C.ink, justifyContent: "center", marginVertical: 8 },
  primaryButtonText: { color: C.white, fontWeight: "600", fontSize: 14 },
  secondaryButton: { alignSelf: "flex-start", flexDirection: "row", gap: 8, alignItems: "center", justifyContent: "center", minHeight: 42, borderWidth: 1, borderColor: C.line, borderRadius: 22, paddingHorizontal: 15, backgroundColor: C.white, marginTop: 8 },
  secondaryButtonText: { color: C.ink, fontSize: 13, fontWeight: "500" },
  projectCard: { flexDirection: "row", alignItems: "center", gap: 12, minHeight: 72, padding: 11, borderRadius: 17, backgroundColor: C.white, borderWidth: 1, borderColor: C.line, marginBottom: 7 },
  projectIcon: { width: 42, height: 42, alignItems: "center", justifyContent: "center", borderRadius: 14 },
  textField: { borderWidth: 1, borderColor: C.line, backgroundColor: C.white, borderRadius: 15, paddingHorizontal: 13, paddingVertical: 12, fontSize: 14, color: C.ink, minHeight: 48, outlineStyle: "none" as never },
  fieldLabel: { color: C.ink, fontSize: 13, fontWeight: "600", marginTop: 9, marginBottom: -3 },
  note: { flex: 1, color: C.secondary, fontSize: 12, lineHeight: 18 },
  artifactGrid: { flexDirection: "row", flexWrap: "wrap", gap: 11, marginTop: 6 },
  artifactCard: { width: "47%", paddingBottom: 6 },
  artifactPreview: { height: 112, borderRadius: 16, alignItems: "center", justifyContent: "center", marginBottom: 8 },
  filterRow: { flexDirection: "row", gap: 7, marginTop: 2 },
  filterChip: { borderWidth: 1, borderColor: C.line, borderRadius: 18, paddingHorizontal: 13, paddingVertical: 7, backgroundColor: C.white },
  filterChipSelected: { backgroundColor: C.ink, borderColor: C.ink },
  filterText: { color: C.secondary, fontSize: 12 },
  filterTextSelected: { color: C.white },
  codeHero: { alignItems: "flex-start", backgroundColor: "#F2EFE9", borderRadius: 20, padding: 18, marginBottom: 8 },
  codeMark: { width: 49, height: 49, borderRadius: 16, backgroundColor: C.white, alignItems: "center", justifyContent: "center", marginBottom: 8 },
  panelRow: { minHeight: 58, flexDirection: "row", alignItems: "center", gap: 10, paddingHorizontal: 3, paddingVertical: 8, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: C.line, borderRadius: 9 },
  settingGroup: { marginBottom: 14 },
  profileHero: { alignItems: "center", paddingVertical: 16, marginBottom: 6 },
  largeAvatar: { width: 74, height: 74, borderRadius: 37, backgroundColor: "#E7D8C8", alignItems: "center", justifyContent: "center", marginBottom: 8 },
  largeAvatarText: { color: "#73533F", fontSize: 27, fontWeight: "600" },
  warningCard: { flexDirection: "row", gap: 9, alignItems: "flex-start", backgroundColor: "#F5F1EA", borderRadius: 14, padding: 12, marginTop: 9 },
  voiceHalo: { width: 104, height: 104, borderRadius: 52, backgroundColor: "#F2E6DC", alignItems: "center", justifyContent: "center", marginBottom: 20 },
  usageCard: { borderWidth: 1, borderColor: C.line, borderRadius: 16, padding: 14, backgroundColor: C.white, marginTop: 5 },
  usageCardTop: { flexDirection: "row", alignItems: "center", justifyContent: "space-between" },
  usageValue: { color: C.secondary, fontSize: 12, fontWeight: "600" },
  progressTrack: { height: 6, backgroundColor: C.faint, borderRadius: 5, marginTop: 11, marginBottom: 6, overflow: "hidden" },
  progressValue: { height: 6, borderRadius: 5, backgroundColor: C.terracotta },
  connectLabel: { color: C.terracottaDark, fontSize: 12, fontWeight: "600", paddingRight: 3 },
  aboutMark: { width: 66, height: 66, borderRadius: 23, backgroundColor: "#F2E6DC", alignItems: "center", justifyContent: "center" },
  versionLabel: { color: C.muted, fontSize: 11, marginTop: 12 },
  projectDetailHero: { alignItems: "flex-start", paddingVertical: 11, gap: 6 },
  artifactToolbar: { flexDirection: "row", alignItems: "center", justifyContent: "space-between" },
  artifactDocument: { borderWidth: 1, borderColor: C.line, borderRadius: 17, backgroundColor: C.white, minHeight: 350, padding: 20, marginTop: 4 },
  artifactKicker: { color: C.terracottaDark, fontSize: 10, fontWeight: "700", letterSpacing: 1.1 },
  artifactTitle: { color: C.ink, fontSize: 25, fontWeight: "600", letterSpacing: -0.5, marginTop: 12, marginBottom: 21 },
  artifactBody: { color: C.ink, fontSize: 14, lineHeight: 23, marginTop: 9 },
  artifactRule: { height: 1, backgroundColor: C.line, marginTop: 20, marginBottom: 9 },
  memoryCard: { borderWidth: 1, borderColor: C.line, backgroundColor: C.white, borderRadius: 15, padding: 14, marginVertical: 7 },
  toggleRow: { flexDirection: "row", alignItems: "center", gap: 10, paddingVertical: 12, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: C.line },
  toggleTrack: { width: 42, height: 25, borderRadius: 14, backgroundColor: "#D5D1CA", justifyContent: "center", paddingHorizontal: 3 },
  toggleTrackOn: { backgroundColor: C.terracotta },
  toggleThumb: { width: 19, height: 19, borderRadius: 10, backgroundColor: C.white },
  toggleThumbOn: { alignSelf: "flex-end" },
  researchMark: { width: 45, height: 45, borderRadius: 15, backgroundColor: "#F2E6DC", alignItems: "center", justifyContent: "center", marginBottom: 4 },
});
