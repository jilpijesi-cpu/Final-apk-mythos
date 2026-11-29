import { Ionicons } from "@expo/vector-icons";
import {
  Modal,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
  type KeyboardTypeOptions,
} from "react-native";
import type { ChatMessage } from "@/lib/claude-demo";
import { AssistantContent } from "@/components/claude/Markdown";

export const C = {
  paper: "#FAF9F5",
  panel: "#F3F1EC",
  white: "#FFFFFF",
  ink: "#141413",
  secondary: "#616161",
  muted: "#8C8983",
  line: "#E8E4DD",
  faint: "#F0EDE7",
  terracotta: "#D97757",
  terracottaDark: "#B85E42",
  green: "#668071",
  blue: "#647889",
};

export type AppIconName = React.ComponentProps<typeof Ionicons>["name"];

export function ClaudeMark({ size = 27, color = C.terracotta }: { size?: number; color?: string }) {
  return (
    <View style={{ width: size, height: size, alignItems: "center", justifyContent: "center" }}>
      <View style={{ position: "absolute", width: size * 0.13, height: size * 0.82, borderRadius: 99, backgroundColor: color }} />
      <View style={{ position: "absolute", width: size * 0.82, height: size * 0.13, borderRadius: 99, backgroundColor: color }} />
      <View style={{ position: "absolute", width: size * 0.13, height: size * 0.82, borderRadius: 99, backgroundColor: color, transform: [{ rotate: "45deg" }] }} />
      <View style={{ position: "absolute", width: size * 0.13, height: size * 0.82, borderRadius: 99, backgroundColor: color, transform: [{ rotate: "-45deg" }] }} />
      <View style={{ width: size * 0.23, height: size * 0.23, borderRadius: 99, backgroundColor: C.paper }} />
    </View>
  );
}

export function IconButton({
  name,
  onPress,
  size = 20,
  color = C.ink,
  backgroundColor = "transparent",
  disabled = false,
  accessibilityLabel,
}: {
  name: AppIconName;
  onPress: () => void;
  size?: number;
  color?: string;
  backgroundColor?: string;
  disabled?: boolean;
  accessibilityLabel: string;
}) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel}
      disabled={disabled}
      onPress={onPress}
      style={({ pressed }) => [styles.iconButton, { backgroundColor, opacity: disabled ? 0.38 : pressed ? 0.64 : 1 }]}
    >
      <Ionicons name={name} size={size} color={color} />
    </Pressable>
  );
}

export function TopBar({
  title,
  subtitle,
  onMenu,
  onNewChat,
  onMore,
  onTitle,
  canGoBack,
  onBack,
}: {
  title: string;
  subtitle?: string;
  onMenu: () => void;
  onNewChat: () => void;
  onMore: () => void;
  onTitle?: () => void;
  canGoBack?: boolean;
  onBack?: () => void;
}) {
  return (
    <View style={styles.topBar}>
      {canGoBack ? (
        <IconButton name="chevron-back" onPress={onBack ?? onMenu} accessibilityLabel="Kembali" />
      ) : (
        <IconButton name="menu-outline" onPress={onMenu} accessibilityLabel="Buka navigasi" />
      )}
      <Pressable onPress={onTitle} style={styles.topTitleBox}>
        <Text style={styles.topTitle}>{title}</Text>
        {subtitle ? <Text style={styles.topSubtitle}>{subtitle}</Text> : null}
        {onTitle && <Ionicons name="chevron-down" size={14} color={C.secondary} style={{ marginLeft: 4 }} />}
      </Pressable>
      <View style={styles.topActions}>
        <IconButton name="create-outline" onPress={onNewChat} accessibilityLabel="Chat baru" />
        <IconButton name="ellipsis-horizontal" onPress={onMore} accessibilityLabel="Opsi lainnya" />
      </View>
    </View>
  );
}

export function ChatBubble({ message, streaming = false }: { message: ChatMessage; streaming?: boolean }) {
  const user = message.role === "user";
  return (
    <View style={[styles.messageRow, user ? styles.userRow : styles.assistantRow]}>
      {!user && <View style={styles.assistantMark}><ClaudeMark size={18} color={C.terracotta} /></View>}
      <View style={[styles.messageContent, user ? styles.userBubble : styles.assistantBubble]}>
        {user ? <Text style={[styles.messageText, styles.userMessageText]}>{message.text}</Text> : <AssistantContent text={message.text} streaming={streaming} />}
      </View>
    </View>
  );
}

export function ChatComposer({
  value,
  onChange,
  onSend,
  onTools,
  onVoice,
  onStop,
  streaming = false,
  disabled = false,
  placeholder = "Kirim pesan ke Claude",
}: {
  value: string;
  onChange: (value: string) => void;
  onSend: () => void;
  onTools: () => void;
  onVoice: () => void;
  onStop?: () => void;
  streaming?: boolean;
  disabled?: boolean;
  placeholder?: string;
}) {
  const active = value.trim().length > 0;
  return (
    <View style={styles.composerOuter}>
      <View style={styles.composer}>
        <TextInput
          accessibilityLabel="Pesan untuk Claude"
          value={value}
          onChangeText={onChange}
          placeholder={placeholder}
          placeholderTextColor={C.muted}
          multiline
          maxLength={6000}
          editable={!disabled}
          style={styles.composerInput}
          returnKeyType="default"
          textAlignVertical="top"
        />
        <View style={styles.composerControls}>
          <View style={styles.composerLeft}>
            <IconButton name="add" onPress={onTools} size={21} backgroundColor={C.faint} accessibilityLabel="Tambah lampiran atau alat" />
          <Text style={styles.composerHint}>Tambah file atau pilih alat</Text>
          </View>
          <View style={styles.composerRight}>
            <IconButton name="mic-outline" onPress={onVoice} size={19} accessibilityLabel="Mode suara demo" />
            <Pressable
              accessibilityRole="button"
              accessibilityLabel={streaming ? "Hentikan balasan" : "Kirim pesan"}
              onPress={streaming ? onStop : onSend}
              disabled={streaming ? false : (!active || disabled)}
              style={({ pressed }) => [styles.sendButton, { backgroundColor: streaming || active ? C.ink : C.line, opacity: pressed ? 0.75 : 1 }]}
            >
              <Ionicons name={streaming ? "stop" : "arrow-up"} size={streaming ? 15 : 19} color={C.white} />
            </Pressable>
          </View>
        </View>
      </View>
      <Text style={styles.disclaimer}>Claude dapat membuat kesalahan. Periksa kembali informasi penting.</Text>
    </View>
  );
}

export function BottomSheet({
  visible,
  title,
  onClose,
  children,
}: {
  visible: boolean;
  title: string;
  onClose: () => void;
  children: React.ReactNode;
}) {
  return (
    <Modal visible={visible} animationType="slide" transparent onRequestClose={onClose} statusBarTranslucent>
      <View style={styles.modalRoot}>
        <Pressable style={styles.scrim} onPress={onClose} accessibilityLabel="Tutup panel" />
        <View style={styles.sheet}>
          <View style={styles.sheetHandle} />
          <View style={styles.sheetHeader}>
            <Text style={styles.sheetTitle}>{title}</Text>
            <IconButton name="close" onPress={onClose} size={19} backgroundColor={C.faint} accessibilityLabel="Tutup" />
          </View>
          <ScrollView keyboardShouldPersistTaps="handled" showsVerticalScrollIndicator={false} contentContainerStyle={styles.sheetContent}>
            {children}
          </ScrollView>
        </View>
      </View>
    </Modal>
  );
}

export function SheetRow({
  icon,
  title,
  detail,
  onPress,
  trailing,
  color = C.ink,
}: {
  icon: AppIconName;
  title: string;
  detail?: string;
  onPress: () => void;
  trailing?: React.ReactNode;
  color?: string;
}) {
  return (
    <Pressable onPress={onPress} style={({ pressed }) => [styles.sheetRow, pressed && { backgroundColor: C.faint }]}>
      <View style={styles.sheetRowIcon}><Ionicons name={icon} size={19} color={color} /></View>
      <View style={styles.sheetRowText}>
        <Text style={[styles.sheetRowTitle, { color }]}>{title}</Text>
        {detail ? <Text style={styles.sheetRowDetail}>{detail}</Text> : null}
      </View>
      {trailing ?? <Ionicons name="chevron-forward" size={16} color={C.muted} />}
    </Pressable>
  );
}

export function Drawer({
  visible,
  conversations,
  activeId,
  onClose,
  onNewChat,
  onOpen,
  onSearch,
  onSection,
  onProfile,
}: {
  visible: boolean;
  conversations: { id: string; title: string }[];
  activeId: string;
  onClose: () => void;
  onNewChat: () => void;
  onOpen: (id: string) => void;
  onSearch: () => void;
  onSection: (section: string) => void;
  onProfile: () => void;
}) {
  return (
    <Modal visible={visible} animationType="fade" transparent onRequestClose={onClose} statusBarTranslucent>
      <View style={styles.drawerRoot}>
        <Pressable onPress={onClose} style={styles.drawerBackdrop} accessibilityLabel="Tutup navigasi" />
        <View style={styles.drawer}>
          <View style={styles.drawerHeader}>
            <View style={styles.brandLockup}><ClaudeMark size={25} /><Text style={styles.brandName}>Claude</Text></View>
            <IconButton name="close" onPress={onClose} size={19} backgroundColor={C.white} accessibilityLabel="Tutup" />
          </View>
          <Pressable onPress={onNewChat} style={({ pressed }) => [styles.newChatButton, pressed && { opacity: 0.75 }]}>
            <Ionicons name="create-outline" size={19} color={C.ink} />
            <Text style={styles.newChatText}>Chat baru</Text>
            <Text style={styles.shortcut}>⌘ K</Text>
          </Pressable>
          <Pressable onPress={onSearch} style={styles.drawerSearch}>
            <Ionicons name="search-outline" size={18} color={C.secondary} />
            <Text style={styles.drawerSearchText}>Cari</Text>
            <Ionicons name="options-outline" size={17} color={C.muted} />
          </Pressable>
          <View style={styles.drawerQuickLinks}>
            <DrawerLink icon="folder-outline" label="Proyek" onPress={() => onSection("projects")} />
            <DrawerLink icon="code-slash-outline" label="Claude Code" onPress={() => onSection("code")} />
            <DrawerLink icon="albums-outline" label="Artefak" onPress={() => onSection("artifacts")} />
          </View>
          <View style={styles.recentHeading}>
            <Text style={styles.recentLabel}>Terbaru</Text>
            <IconButton name="time-outline" onPress={() => onSection("history")} size={17} color={C.secondary} accessibilityLabel="Semua riwayat" />
          </View>
          <ScrollView style={styles.recentList} showsVerticalScrollIndicator={false}>
            {conversations.map((item) => (
              <Pressable key={item.id} onPress={() => onOpen(item.id)} style={[styles.recentItem, item.id === activeId && { backgroundColor: "#ECE8E0" }]}>
                <Text numberOfLines={1} style={styles.recentText}>{item.title}</Text>
              </Pressable>
            ))}
          </ScrollView>
          <Pressable style={styles.drawerProfile} onPress={onProfile}>
            <View style={styles.avatar}><Text style={styles.avatarText}>K</Text></View>
            <View style={{ flex: 1 }}><Text style={styles.profileName}>Akun demo</Text><Text style={styles.profilePlan}>Pratinjau lokal</Text></View>
            <Ionicons name="ellipsis-horizontal" size={18} color={C.secondary} />
          </Pressable>
        </View>
      </View>
    </Modal>
  );
}

function DrawerLink({ icon, label, onPress }: { icon: AppIconName; label: string; onPress: () => void }) {
  return (
    <Pressable onPress={onPress} style={({ pressed }) => [styles.drawerLink, pressed && { backgroundColor: "#ECE8E0" }]}>
      <Ionicons name={icon} size={19} color={C.secondary} />
      <Text style={styles.drawerLinkText}>{label}</Text>
    </Pressable>
  );
}

export function SearchField({
  value,
  onChange,
  placeholder = "Cari percakapan",
  keyboardType,
}: {
  value: string;
  onChange: (text: string) => void;
  placeholder?: string;
  keyboardType?: KeyboardTypeOptions;
}) {
  return (
    <View style={styles.searchField}>
      <Ionicons name="search-outline" size={19} color={C.secondary} />
      <TextInput value={value} onChangeText={onChange} placeholder={placeholder} placeholderTextColor={C.muted} autoFocus style={styles.searchInput} keyboardType={keyboardType} />
      {!!value && <Pressable onPress={() => onChange("")}><Ionicons name="close-circle" size={18} color={C.muted} /></Pressable>}
    </View>
  );
}

const styles = StyleSheet.create({
  iconButton: { width: 40, height: 40, borderRadius: 20, alignItems: "center", justifyContent: "center" },
  topBar: { height: 58, paddingHorizontal: 10, flexDirection: "row", alignItems: "center", borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: C.line },
  topTitleBox: { flex: 1, minWidth: 0, marginLeft: 5, flexDirection: "row", alignItems: "center" },
  topTitle: { color: C.ink, fontSize: 16, fontWeight: "600" },
  topSubtitle: { color: C.secondary, fontSize: 12, marginLeft: 7 },
  topActions: { flexDirection: "row", alignItems: "center", gap: 0 },
  messageRow: { width: "100%", flexDirection: "row", alignItems: "flex-start", paddingHorizontal: 17, marginBottom: 22 },
  userRow: { justifyContent: "flex-end" },
  assistantRow: { justifyContent: "flex-start" },
  assistantMark: { width: 28, paddingTop: 4 },
  messageContent: { maxWidth: "86%" },
  userBubble: { backgroundColor: "#F0EDE7", borderRadius: 21, borderTopRightRadius: 7, paddingHorizontal: 15, paddingVertical: 12 },
  assistantBubble: { paddingTop: 2, flexShrink: 1 },
  messageText: { color: C.ink, fontSize: 16, lineHeight: 24 },
  userMessageText: { color: "#302F2B" },
  composerOuter: { paddingHorizontal: 14, paddingTop: 10, paddingBottom: Platform.OS === "web" ? 11 : 6, backgroundColor: C.paper },
  composer: { backgroundColor: C.white, borderWidth: 1, borderColor: "#E5E0D8", borderRadius: 26, paddingHorizontal: 13, paddingTop: 12, paddingBottom: 8, boxShadow: "0px 2px 7px rgba(74, 61, 45, 0.045)", elevation: 1 },
  composerInput: { minHeight: 36, maxHeight: 112, color: C.ink, fontSize: 16, lineHeight: 23, paddingHorizontal: 3, paddingTop: 1, paddingBottom: 4, outlineStyle: "none" as never },
  composerControls: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", marginTop: 1 },
  composerLeft: { flexDirection: "row", gap: 8, alignItems: "center" },
  composerRight: { flexDirection: "row", gap: 1, alignItems: "center" },
  composerHint: { fontSize: 10, color: C.muted },
  sendButton: { width: 34, height: 34, borderRadius: 17, alignItems: "center", justifyContent: "center", marginLeft: 3 },
  disclaimer: { color: C.muted, fontSize: 10, textAlign: "center", marginTop: 6, paddingHorizontal: 6 },
  modalRoot: { flex: 1, justifyContent: "flex-end" },
  scrim: { ...StyleSheet.absoluteFill, backgroundColor: "rgba(33,31,27,0.27)" },
  sheet: { maxHeight: "82%", minHeight: 210, borderTopLeftRadius: 26, borderTopRightRadius: 26, backgroundColor: C.paper, paddingHorizontal: 18, paddingBottom: Platform.OS === "web" ? 18 : 28 },
  sheetHandle: { width: 38, height: 4, borderRadius: 3, backgroundColor: "#D6D1C8", alignSelf: "center", marginTop: 9, marginBottom: 10 },
  sheetHeader: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", marginBottom: 7 },
  sheetTitle: { fontSize: 17, fontWeight: "600", color: C.ink },
  sheetContent: { paddingBottom: 8 },
  sheetRow: { flexDirection: "row", alignItems: "center", minHeight: 56, borderRadius: 14, paddingHorizontal: 7, gap: 12 },
  sheetRowIcon: { width: 33, height: 33, borderRadius: 11, backgroundColor: C.faint, alignItems: "center", justifyContent: "center" },
  sheetRowText: { flex: 1, paddingVertical: 8 },
  sheetRowTitle: { color: C.ink, fontSize: 14, fontWeight: "500" },
  sheetRowDetail: { color: C.secondary, fontSize: 12, marginTop: 3, lineHeight: 17 },
  drawerRoot: { flex: 1, flexDirection: "row" },
  drawerBackdrop: { ...StyleSheet.absoluteFill, backgroundColor: "rgba(22,21,19,0.30)" },
  drawer: { width: "86%", maxWidth: 365, backgroundColor: C.panel, paddingTop: Platform.OS === "web" ? 14 : 42, paddingHorizontal: 16, paddingBottom: Platform.OS === "web" ? 12 : 25 },
  drawerHeader: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", marginBottom: 12 },
  brandLockup: { flexDirection: "row", alignItems: "center", gap: 8 },
  brandName: { fontSize: 19, fontWeight: "600", color: C.ink, letterSpacing: -0.4 },
  newChatButton: { flexDirection: "row", alignItems: "center", gap: 11, height: 48, borderRadius: 14, backgroundColor: C.white, paddingHorizontal: 13, borderWidth: 1, borderColor: C.line },
  newChatText: { flex: 1, color: C.ink, fontSize: 14, fontWeight: "500" },
  shortcut: { color: C.muted, fontSize: 11 },
  drawerSearch: { flexDirection: "row", alignItems: "center", gap: 10, height: 45, paddingHorizontal: 12, marginTop: 8, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: C.line },
  drawerSearchText: { flex: 1, fontSize: 14, color: C.secondary },
  drawerQuickLinks: { paddingTop: 9, paddingBottom: 9, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: C.line },
  drawerLink: { flexDirection: "row", alignItems: "center", gap: 11, height: 43, borderRadius: 12, paddingHorizontal: 9 },
  drawerLinkText: { color: C.ink, fontSize: 14, fontWeight: "500" },
  recentHeading: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", marginTop: 10, marginBottom: 4, paddingLeft: 8 },
  recentLabel: { color: C.secondary, fontSize: 12, fontWeight: "600", letterSpacing: 0.2 },
  recentList: { flex: 1, marginBottom: 8 },
  recentItem: { minHeight: 38, borderRadius: 11, justifyContent: "center", paddingHorizontal: 9 },
  recentText: { color: C.ink, fontSize: 13 },
  drawerProfile: { flexDirection: "row", alignItems: "center", gap: 10, minHeight: 57, borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: C.line, paddingTop: 9 },
  avatar: { width: 34, height: 34, borderRadius: 17, backgroundColor: "#E7D8C8", alignItems: "center", justifyContent: "center" },
  avatarText: { color: "#73533F", fontSize: 14, fontWeight: "600" },
  profileName: { color: C.ink, fontSize: 13, fontWeight: "600" },
  profilePlan: { color: C.secondary, fontSize: 11, marginTop: 2 },
  searchField: { height: 48, flexDirection: "row", alignItems: "center", gap: 9, backgroundColor: C.white, borderWidth: 1, borderColor: C.line, borderRadius: 15, paddingHorizontal: 13 },
  searchInput: { flex: 1, height: 46, color: C.ink, fontSize: 15, outlineStyle: "none" as never },
});
