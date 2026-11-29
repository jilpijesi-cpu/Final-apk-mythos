import AsyncStorage from "@react-native-async-storage/async-storage";
import { Ionicons } from "@expo/vector-icons";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  Keyboard,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { ChatComposer, ChatBubble, BottomSheet, C, ClaudeMark, Drawer, SheetRow, TopBar } from "@/components/claude/primitives";
import { FeaturePanel, type Section } from "@/components/claude/FeaturePanel";
import { activeEntry, setActiveProvider, useKeyState } from "@/lib/key-store";
import { PROVIDERS, streamChat } from "@/lib/providers";
import { CHAT_SUGGESTIONS, DEMO_CONVERSATIONS, makeId, titleFromMessage, type Conversation, type ChatMessage, type LocalProject, type ProjectDraft } from "@/lib/claude-demo";

const STORAGE_KEY = "claude-ui-reconstruction.v1.conversations";
const PROJECTS_STORAGE_KEY = "claude-ui-reconstruction.v1.projects";
const NO_KEY_MESSAGE = "Belum ada key API. Buka Opsi (⋯) → Setelan → Kunci API, lalu tempel key dari penyedia AI mana pun. Penyedianya akan terdeteksi otomatis.";
type SheetName = "model" | "tools" | "attachments" | "more" | null;

export default function HomeScreen() {
  const [conversations, setConversations] = useState<Conversation[]>(DEMO_CONVERSATIONS);
  const [isHydrated, setIsHydrated] = useState(false);
  const [projects, setProjects] = useState<LocalProject[]>([]);
  const [projectsHydrated, setProjectsHydrated] = useState(false);
  const [selectedProject, setSelectedProject] = useState<LocalProject | null>(null);
  const [activeId, setActiveId] = useState("");
  const [draft, setDraft] = useState("");
  const [section, setSection] = useState<Section | "home">("home");
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [sheet, setSheet] = useState<SheetName>(null);
  const abortRef = useRef<AbortController | null>(null);
  const [streamingId, setStreamingId] = useState("");
  const keyState = useKeyState();
  const activeKey = activeEntry(keyState);
  const [isTyping, setIsTyping] = useState(false);
  const [toast, setToast] = useState("");
  const scrollRef = useRef<ScrollView>(null);
  const toastTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const current = useMemo(() => conversations.find((item) => item.id === activeId), [conversations, activeId]);
  const messages = current?.messages ?? [];

  useEffect(() => {
    let mounted = true;
    AsyncStorage.getItem(STORAGE_KEY).then((stored) => {
      if (!mounted) return;
      if (stored) {
        try {
          const parsed = JSON.parse(stored) as Conversation[];
          if (Array.isArray(parsed) && parsed.every((item) => item && Array.isArray(item.messages))) setConversations(parsed);
        } catch { /* Ignore invalid local demo data and retain seed conversations. */ }
      }
      setIsHydrated(true);
    }).catch(() => { if (mounted) setIsHydrated(true); });
    return () => { mounted = false; };
  }, []);

  useEffect(() => {
    if (!isHydrated || isTyping) return;
    AsyncStorage.setItem(STORAGE_KEY, JSON.stringify(conversations)).catch(() => undefined);
  }, [conversations, isHydrated, isTyping]);

  useEffect(() => {
    let mounted = true;
    AsyncStorage.getItem(PROJECTS_STORAGE_KEY).then((stored) => {
      if (!mounted) return;
      if (stored) {
        try {
          const parsed: unknown = JSON.parse(stored);
          if (Array.isArray(parsed)) {
            const restored = parsed.filter((item): item is LocalProject => {
              if (!item || typeof item !== "object") return false;
              const project = item as Partial<LocalProject>;
              return typeof project.id === "string" && typeof project.name === "string" && typeof project.instructions === "string" && typeof project.createdAt === "number";
            });
            setProjects((current) => {
              const ids = new Set(current.map((project) => project.id));
              return [...current, ...restored.filter((project) => {
                if (ids.has(project.id)) return false;
                ids.add(project.id);
                return true;
              })];
            });
          }
        } catch { /* Ignore invalid local demo data and keep in-memory projects. */ }
      }
      setProjectsHydrated(true);
    }).catch(() => { if (mounted) setProjectsHydrated(true); });
    return () => { mounted = false; };
  }, []);

  useEffect(() => {
    if (!projectsHydrated) return;
    AsyncStorage.setItem(PROJECTS_STORAGE_KEY, JSON.stringify(projects)).catch(() => undefined);
  }, [projects, projectsHydrated]);

  useEffect(() => () => { if (toastTimer.current) clearTimeout(toastTimer.current); }, []);

  const showToast = useCallback((message: string) => {
    setToast(message);
    if (toastTimer.current) clearTimeout(toastTimer.current);
    toastTimer.current = setTimeout(() => setToast(""), 2300);
  }, []);

  const newChat = useCallback(() => {
    abortRef.current?.abort();
    Keyboard.dismiss();
    setActiveId("");
    setDraft("");
    setSection("home");
    setDrawerOpen(false);
    setSheet(null);
    setIsTyping(false);
  }, []);

  const openConversation = useCallback((id: string) => {
    setActiveId(id);
    setSection("home");
    setDrawerOpen(false);
    setSheet(null);
    setTimeout(() => scrollRef.current?.scrollToEnd({ animated: false }), 100);
  }, []);

  const appendMessage = useCallback(async (text: string) => {
    const trimmed = text.trim();
    if (!trimmed || isTyping) return;
    Keyboard.dismiss();
    setDraft("");
    const time = Date.now();
    const conversationId = activeId || makeId();
    const userMessage: ChatMessage = { id: makeId(), role: "user", text: trimmed, createdAt: time };
    const history = [...(conversations.find((item) => item.id === conversationId)?.messages ?? []), userMessage];
    setConversations((previous) => {
      const existing = previous.find((item) => item.id === conversationId);
      if (existing) return previous.map((item) => item.id === conversationId ? { ...item, title: item.messages.length === 0 ? titleFromMessage(trimmed) : item.title, updatedAt: time, messages: [...item.messages, userMessage] } : item);
      const fresh: Conversation = { id: conversationId, title: titleFromMessage(trimmed), updatedAt: time, messages: [userMessage] };
      return [fresh, ...previous];
    });
    setActiveId(conversationId);
    setIsTyping(true);
    setTimeout(() => scrollRef.current?.scrollToEnd({ animated: true }), 80);
    const assistantId = makeId();
    const patchAssistant = (value: string, create = false) => setConversations((previous) => previous.map((item) => {
      if (item.id !== conversationId) return item;
      const exists = item.messages.some((m) => m.id === assistantId);
      if (!exists) return create ? { ...item, updatedAt: Date.now(), messages: [...item.messages, { id: assistantId, role: "assistant" as const, text: value, createdAt: Date.now() }] } : item;
      return { ...item, messages: item.messages.map((m) => m.id === assistantId ? { ...m, text: value } : m) };
    }));
    if (!activeKey) {
      patchAssistant(NO_KEY_MESSAGE, true);
      setIsTyping(false);
      return;
    }
    const controller = new AbortController();
    abortRef.current = controller;
    let thinkAcc = "";
    let acc = "";
    let started = false;
    let lastFlush = 0;
    const compose = (done = false) => thinkAcc
      ? `<think>${thinkAcc}${acc || done ? "</think>" : ""}${acc}`
      : acc;
    try {
      await streamChat({
        providerId: activeKey.providerId,
        key: activeKey.key,
        model: activeKey.model,
        system: selectedProject?.instructions || undefined,
        signal: controller.signal,
        messages: history.filter((m) => !m.text.startsWith("⚠️") && m.text !== NO_KEY_MESSAGE).map((m) => ({ role: m.role, content: m.text.replace(/<think>[\s\S]*?(<\/think>|$)/g, "").trim() })),
        onDelta: (chunk, kind) => {
          if (kind === "think") thinkAcc += chunk; else acc += chunk;
          const t = Date.now();
          if (!started) { started = true; setStreamingId(assistantId); patchAssistant(compose(), true); lastFlush = t; return; }
          if (t - lastFlush >= 45) { lastFlush = t; patchAssistant(compose()); }
        },
      });
      if (started) patchAssistant(compose(true));
      else if (!controller.signal.aborted) patchAssistant("(Balasan kosong)", true);
    } catch (e: any) {
      const note = `⚠️ ${e?.message ?? "Gagal menghubungi penyedia AI"}`;
      if (started) patchAssistant(`${compose(true)}\n\n${note}`); else patchAssistant(note, true);
    } finally {
      abortRef.current = null;
      setStreamingId("");
      setIsTyping(false);
      setTimeout(() => scrollRef.current?.scrollToEnd({ animated: true }), 80);
    }
  }, [activeId, isTyping, conversations, activeKey, selectedProject]);

  const navigateTo = useCallback((target: string) => {
    setDrawerOpen(false);
    setSheet(null);
    if (target === "search") setSection("search");
    else setSection(target as Section);
  }, []);

  const handleCreateProject = useCallback(() => {
    setSection("project");
  }, []);

  const handleSaveProject = useCallback((draft: ProjectDraft) => {
    const project: LocalProject = { ...draft, id: makeId(), createdAt: Date.now() };
    setProjects((previous) => [project, ...previous]);
    setSelectedProject(project);
    showToast(`Proyek “${project.name}” dibuat lokal`);
  }, [showToast]);

  const handleOpenProject = useCallback((project: LocalProject | null) => {
    setSelectedProject(project);
    setSection("project-detail");
  }, []);

  const toastMessage = toast;
  const title = section === "home" ? "Claude" : "Claude";

  return (
    <SafeAreaView style={styles.safe} edges={["top", "left", "right"]}>
      <KeyboardAvoidingView style={styles.root} behavior={Platform.OS === "ios" ? "padding" : undefined}>
        {section === "home" ? (
          <>
            <TopBar
              title={activeKey ? activeKey.model : title}
              subtitle={current ? undefined : undefined}
              onMenu={() => setDrawerOpen(true)}
              onNewChat={newChat}
              onMore={() => setSheet("more")}
              onTitle={() => setSheet("model")}
            />
            <ScrollView
              ref={scrollRef}
              style={styles.chatScroll}
              contentContainerStyle={[styles.chatContent, messages.length === 0 && styles.emptyChatContent]}
              keyboardShouldPersistTaps="handled"
              showsVerticalScrollIndicator={false}
              onContentSizeChange={() => { if (messages.length) scrollRef.current?.scrollToEnd({ animated: !isTyping }); }}
            >
              {messages.length === 0 ? (
                <View style={styles.welcome}>
                  <ClaudeMark size={38} />
                  <Text style={styles.welcomeTitle}>Apa yang bisa saya bantu?</Text>
                  <Text style={styles.welcomeSubtitle}>Tanyakan apa saja, atau pilih salah satu untuk mulai.</Text>
                  <View style={styles.suggestions}>
                    {CHAT_SUGGESTIONS.map((item) => (
                      <Pressable key={item.title} onPress={() => setDraft(item.title === "Tulis" ? "Bantu saya menulis…" : item.title === "Belajar" ? "Jelaskan topik ini kepada saya…" : item.title === "Buat kode" ? "Bantu saya membuat kode untuk…" : "Mari kita curah ide tentang…")} style={({ pressed }) => [styles.suggestionCard, pressed && { backgroundColor: "#F2EEE7" }]}>
                        <Ionicons name={item.icon} size={18} color={C.secondary} />
                        <View style={{ flex: 1 }}><Text style={styles.suggestionTitle}>{item.title}</Text><Text style={styles.suggestionDetail}>{item.detail}</Text></View>
                        <Ionicons name="arrow-up-outline" size={14} color={C.muted} />
                      </Pressable>
                    ))}
                  </View>
                </View>
              ) : (
                <View style={styles.messages}>
                  {messages.map((message) => <ChatBubble key={message.id} message={message} streaming={message.id === streamingId} />)}
                  {isTyping && !streamingId && <View style={styles.typing}><ClaudeMark size={17} /><Text style={styles.typingText}>Berpikir…</Text></View>}
                  <View style={{ height: 8 }} />
                </View>
              )}
            </ScrollView>
            <ChatComposer
              value={draft}
              onChange={setDraft}
              onSend={() => appendMessage(draft)}
              onTools={() => setSheet("tools")}
              onVoice={() => setSection("voice")}
              streaming={isTyping}
              onStop={() => abortRef.current?.abort()}
            />
          </>
        ) : (
          <FeaturePanel
            section={section}
            conversations={conversations}
            projects={projects}
            selectedProject={selectedProject}
            onBack={() => setSection("home")}
            onOpenConversation={openConversation}
            onOpenProject={handleOpenProject}
            onNavigate={navigateTo}
            onCreateProject={handleCreateProject}
            onSaveProject={handleSaveProject}
            onToast={showToast}
          />
        )}
        {drawerOpen && (
          <Drawer
            visible={drawerOpen}
            conversations={conversations}
            activeId={activeId}
            onClose={() => setDrawerOpen(false)}
            onNewChat={newChat}
            onOpen={openConversation}
            onSearch={() => navigateTo("search")}
            onSection={navigateTo}
            onProfile={() => navigateTo("profile")}
          />
        )}
        <BottomSheet visible={!!sheet} title={sheetTitle(sheet)} onClose={() => setSheet(null)}>
          {sheet === "model" && <>
            {Object.values(keyState.keys).map((item) => (
              <SheetRow key={item.providerId} icon="sparkles-outline" title={PROVIDERS[item.providerId].name} detail={item.model} onPress={() => { setActiveProvider(item.providerId); setSheet(null); showToast(`${PROVIDERS[item.providerId].name} dipilih`); }} trailing={keyState.active === item.providerId ? <Ionicons name="checkmark-circle" size={21} color={C.terracotta} /> : undefined} />
            ))}
            <SheetRow icon="key-outline" title="Kelola kunci API" detail="Tambah key — penyedia terdeteksi otomatis" onPress={() => navigateTo("apikey")} />
          </>}
          {sheet === "tools" && <>
            <SheetRow icon="attach-outline" title="Tambahkan foto atau file" detail="Gambar, PDF, dokumen, dan lainnya" onPress={() => { setSheet("attachments"); }} />
            <SheetRow icon="globe-outline" title="Penelusuran web" detail="Tampilkan kontrol pencarian" onPress={() => { setSheet(null); showToast("Penelusuran web tidak tersambung pada demo"); }} />
            <SheetRow icon="flask-outline" title="Penelitian mendalam" detail="Jelajahi topik secara terperinci" onPress={() => navigateTo("research")} />
            <SheetRow icon="code-slash-outline" title="Claude Code" detail="Sesi coding dan proyek" onPress={() => navigateTo("code")} />
            <SheetRow icon="mic-outline" title="Percakapan suara" detail="Berbicara dengan Claude" onPress={() => { setSheet(null); setSection("voice"); }} />
          </>}
          {sheet === "attachments" && <>
            <SheetRow icon="camera-outline" title="Kamera" detail="Ambil foto (tidak aktif di demo)" onPress={() => { setSheet(null); showToast("Kamera tidak diaktifkan"); }} />
            <SheetRow icon="images-outline" title="Foto" detail="Pilih dari perangkat" onPress={() => { setSheet(null); showToast("Pemilih foto tidak diaktifkan"); }} />
            <SheetRow icon="document-outline" title="File" detail="PDF, dokumen, spreadsheet, dan lainnya" onPress={() => { setSheet(null); showToast("Unggah file belum diaktifkan"); }} />
            <SheetRow icon="link-outline" title="Tambahkan dari konektor" detail="Google Drive dan sumber lain" onPress={() => navigateTo("connectors")} />
          </>}
          {sheet === "more" && <>
            <SheetRow icon="time-outline" title="Riwayat chat" detail="Lihat percakapan terbaru" onPress={() => navigateTo("history")} />
            <SheetRow icon="folder-outline" title="Proyek" detail="Buka ruang kerja" onPress={() => navigateTo("projects")} />
            <SheetRow icon="albums-outline" title="Artefak" detail="Lihat hasil kerja" onPress={() => navigateTo("artifacts")} />
            <SheetRow icon="briefcase-outline" title="Cowork" detail="Ruang kerja dan tugas" onPress={() => navigateTo("cowork")} />
            <SheetRow icon="calendar-outline" title="Tugas terjadwal" detail="Rutinitas dan jadwal" onPress={() => navigateTo("tasks")} />
            <SheetRow icon="settings-outline" title="Setelan" detail="Preferensi dan akun" onPress={() => navigateTo("settings")} />
            <SheetRow icon="help-circle-outline" title="Tentang demo" detail="Batasan prototipe" onPress={() => navigateTo("about")} />
          </>}
        </BottomSheet>
        {!!toastMessage && <View pointerEvents="none" style={styles.toast}><Text style={styles.toastText}>{toastMessage}</Text></View>}
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}

function sheetTitle(sheet: SheetName) {
  if (sheet === "model") return "Pilih model";
  if (sheet === "tools") return "Alat";
  if (sheet === "attachments") return "Tambahkan ke chat";
  return "Opsi";
}

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: C.paper },
  root: { flex: 1, backgroundColor: C.paper, alignSelf: "center", width: "100%", maxWidth: 540, position: "relative" },
  chatScroll: { flex: 1 },
  chatContent: { flexGrow: 1, paddingTop: 20, paddingBottom: 18 },
  emptyChatContent: { justifyContent: "center" },
  welcome: { width: "100%", alignItems: "center", justifyContent: "center", paddingHorizontal: 19, paddingTop: 9, paddingBottom: 18 },
  welcomeTitle: { color: C.ink, fontSize: 27, lineHeight: 34, fontWeight: "500", letterSpacing: -0.6, marginTop: 17, textAlign: "center", fontFamily: Platform.OS === "web" ? "Georgia, serif" : "serif" },
  welcomeSubtitle: { color: C.secondary, fontSize: 13, lineHeight: 19, textAlign: "center", marginTop: 8, marginBottom: 22 },
  suggestions: { width: "100%", flexDirection: "row", flexWrap: "wrap", gap: 9, justifyContent: "center" },
  suggestionCard: { width: "48%", minHeight: 80, backgroundColor: C.white, borderRadius: 15, borderWidth: 1, borderColor: C.line, padding: 11, flexDirection: "row", alignItems: "center", gap: 8 },
  suggestionTitle: { color: C.ink, fontSize: 13, fontWeight: "600" },
  suggestionDetail: { color: C.secondary, fontSize: 10, lineHeight: 14, marginTop: 3 },
  messages: { paddingTop: 7, paddingBottom: 7 },
  typing: { flexDirection: "row", alignItems: "center", gap: 8, paddingHorizontal: 22, paddingTop: 3 },
  typingText: { color: C.secondary, fontSize: 12 },
  toast: { position: "absolute", bottom: 88, left: 26, right: 26, paddingHorizontal: 15, paddingVertical: 12, borderRadius: 14, backgroundColor: "#2C2A26", alignItems: "center", boxShadow: "0px 4px 10px rgba(0, 0, 0, 0.16)", elevation: 4 },
  toastText: { color: C.white, fontSize: 13, textAlign: "center" },
});
