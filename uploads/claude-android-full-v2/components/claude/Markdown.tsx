import { useState } from "react";
import { Ionicons } from "@expo/vector-icons";
import { ActivityIndicator, Platform, Pressable, StyleSheet, Text, View } from "react-native";
import { C } from "@/components/claude/primitives";

const mono = Platform.select({ ios: "Menlo", android: "monospace", default: "monospace" });

type Block =
  | { t: "code"; text: string; lang: string }
  | { t: "h"; level: number; text: string }
  | { t: "li"; marker: string; text: string }
  | { t: "quote"; text: string }
  | { t: "p"; text: string }
  | { t: "gap" };

function parse(src: string): Block[] {
  const blocks: Block[] = [];
  const lines = src.split("\n");
  let i = 0;
  while (i < lines.length) {
    const line = lines[i];
    if (line.trimStart().startsWith("```")) {
      const lang = line.trimStart().slice(3).trim().toLowerCase().split(/\s+/)[0] ?? "";
      const code: string[] = [];
      i++;
      while (i < lines.length && !lines[i].trimStart().startsWith("```")) code.push(lines[i++]);
      i++; // lewati penutup (atau akhir teks bila streaming belum menutup)
      blocks.push({ t: "code", text: code.join("\n"), lang });
      continue;
    }
    const h = /^(#{1,4})\s+(.*)$/.exec(line);
    const ul = /^\s*[-*+]\s+(.*)$/.exec(line);
    const ol = /^\s*(\d+)[.)]\s+(.*)$/.exec(line);
    if (h) blocks.push({ t: "h", level: h[1].length, text: h[2] });
    else if (ul) blocks.push({ t: "li", marker: "•", text: ul[1] });
    else if (ol) blocks.push({ t: "li", marker: `${ol[1]}.`, text: ol[2] });
    else if (line.startsWith(">")) blocks.push({ t: "quote", text: line.replace(/^>\s?/, "") });
    else if (line.trim() === "") blocks.push({ t: "gap" });
    else blocks.push({ t: "p", text: line });
    i++;
  }
  return blocks;
}

function Inline({ text, style }: { text: string; style?: object }) {
  const parts = text.split(/(`[^`]+`|\*\*[^*]+\*\*|\*[^*\s][^*]*\*)/g);
  return (
    <Text style={style}>
      {parts.map((part, idx) => {
        if (part.startsWith("`") && part.endsWith("`") && part.length > 2) return <Text key={idx} style={styles.inlineCode}>{part.slice(1, -1)}</Text>;
        if (part.startsWith("**") && part.endsWith("**") && part.length > 4) return <Text key={idx} style={styles.bold}>{part.slice(2, -2)}</Text>;
        if (part.startsWith("*") && part.endsWith("*") && part.length > 2) return <Text key={idx} style={styles.italic}>{part.slice(1, -1)}</Text>;
        return part;
      })}
    </Text>
  );
}

export function Markdown({ text }: { text: string }) {
  const blocks = parse(text);
  return (
    <View>
      {blocks.map((b, idx) => {
        switch (b.t) {
          case "code":
            return <CodeBlock key={idx} code={b.text} lang={b.lang} />;
          case "h":
            return <Inline key={idx} text={b.text} style={[styles.body, styles.heading, b.level <= 2 && { fontSize: 19 }]} />;
          case "li":
            return <View key={idx} style={styles.li}><Text style={[styles.body, styles.marker]}>{b.marker}</Text><View style={{ flex: 1 }}><Inline text={b.text} style={styles.body} /></View></View>;
          case "quote":
            return <View key={idx} style={styles.quote}><Inline text={b.text} style={styles.body} /></View>;
          case "gap":
            return <View key={idx} style={{ height: 8 }} />;
          default:
            return <Inline key={idx} text={b.text} style={styles.body} />;
        }
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  body: { color: C.ink, fontSize: 16, lineHeight: 24 },
  bold: { fontWeight: "700" },
  italic: { fontStyle: "italic" },
  heading: { fontWeight: "700", marginTop: 4 },
  li: { flexDirection: "row", gap: 8, paddingLeft: 2 },
  marker: { minWidth: 18, color: C.secondary },
  quote: { borderLeftWidth: 3, borderLeftColor: C.line, paddingLeft: 10, marginVertical: 2 },
  inlineCode: { fontFamily: mono, fontSize: 14, backgroundColor: "#EFEBE3", color: C.ink },
  codeLang: { fontSize: 10, color: C.muted, marginBottom: 4, textTransform: "uppercase", letterSpacing: 0.6 },
  thinkBox: { backgroundColor: "#F6F3EC", borderRadius: 12, borderWidth: 1, borderColor: C.line, paddingHorizontal: 11, paddingVertical: 8, marginBottom: 8 },
  thinkHeader: { flexDirection: "row", alignItems: "center", gap: 8 },
  thinkTitle: { flex: 1, color: C.secondary, fontSize: 13, fontWeight: "600" },
  thinkText: { color: C.secondary, fontSize: 13, lineHeight: 19, marginTop: 8, fontStyle: "italic" },
  codeBox: { backgroundColor: "#F2EEE7", borderRadius: 10, borderWidth: 1, borderColor: C.line, padding: 11, marginVertical: 6 },
  codeText: { fontFamily: mono, fontSize: 13, lineHeight: 19, color: C.ink },
});

const HASH_LANGS = new Set(["python", "py", "bash", "sh", "shell", "zsh", "yaml", "yml", "ruby", "rb", "toml", "dockerfile", "r", "makefile"]);
const KEYWORDS = new Set(("abstract as async await break case catch class const constructor continue def default defer del delete do elif else enum except export extends " +
  "false final finally fn for from fun func function go if impl implements import in interface is lambda let match mod module new nil none null of override package pass private " +
  "protected pub public raise readonly return self static struct super switch this throw trait true try type typeof undefined use val var void when where while with yield " +
  "int string bool boolean float double char long number any").split(" "));
const SYN = { comment: "#8A857B", string: "#4C7A3C", number: "#B26A00", keyword: "#A8442A", fn: "#2F5FA8", plain: C.ink };

const STRING_SRC = String.raw`"(?:\\.|[^"\\\n])*"?|'(?:\\.|[^'\\\n])*'?|\x60(?:\\.|[^\x60\\])*\x60?`;
const NUM_SRC = String.raw`\b\d+(?:\.\d+)?\b`;
const WORD_SRC = String.raw`\b([A-Za-z_$][\w$]*)\b(\()?`;

type Token = { text: string; color: string; italic?: boolean };

function highlight(code: string, lang: string): Token[] {
  const comment = HASH_LANGS.has(lang) ? String.raw`#.*` : String.raw`\/\/.*|\/\*[\s\S]*?(?:\*\/|$)`;
  const re = new RegExp(`(${comment})|(${STRING_SRC})|(${NUM_SRC})|${WORD_SRC}`, "g");
  const tokens: Token[] = [];
  let last = 0;
  let m: RegExpExecArray | null;
  while ((m = re.exec(code))) {
    if (m.index > last) tokens.push({ text: code.slice(last, m.index), color: SYN.plain });
    if (m[1]) tokens.push({ text: m[1], color: SYN.comment, italic: true });
    else if (m[2]) tokens.push({ text: m[2], color: SYN.string });
    else if (m[3]) tokens.push({ text: m[3], color: SYN.number });
    else if (m[4]) {
      const word = m[4];
      if (KEYWORDS.has(word)) tokens.push({ text: word, color: SYN.keyword });
      else if (m[5]) tokens.push({ text: word, color: SYN.fn });
      else tokens.push({ text: word, color: SYN.plain });
      if (m[5]) tokens.push({ text: "(", color: SYN.plain });
    }
    last = m.index + m[0].length;
    if (m[0].length === 0) re.lastIndex++;
  }
  if (last < code.length) tokens.push({ text: code.slice(last), color: SYN.plain });
  return tokens;
}

function CodeBlock({ code, lang }: { code: string; lang: string }) {
  const tokens = highlight(code, lang);
  return (
    <View style={styles.codeBox}>
      {lang ? <Text style={styles.codeLang}>{lang}</Text> : null}
      <Text selectable style={styles.codeText}>
        {tokens.map((t, i) => <Text key={i} style={{ color: t.color, fontStyle: t.italic ? "italic" : "normal" }}>{t.text}</Text>)}
      </Text>
    </View>
  );
}

function ThinkBox({ text, thinking }: { text: string; thinking: boolean }) {
  const [open, setOpen] = useState(false);
  return (
    <View style={styles.thinkBox}>
      <Pressable onPress={() => setOpen((v) => !v)} style={styles.thinkHeader}>
        {thinking ? <ActivityIndicator size="small" color={C.terracotta} /> : <Ionicons name="bulb-outline" size={16} color={C.secondary} />}
        <Text style={styles.thinkTitle}>{thinking ? "Berpikir…" : "Proses berpikir"}</Text>
        <Ionicons name={open ? "chevron-up" : "chevron-down"} size={15} color={C.muted} />
      </Pressable>
      {open ? <Text selectable style={styles.thinkText}>{text.trim()}</Text> : null}
    </View>
  );
}

/** Jawaban asisten: memisahkan blok <think>…</think> dari jawaban dan merender Markdown. */
export function AssistantContent({ text, streaming }: { text: string; streaming: boolean }) {
  const m = /^\s*<think>([\s\S]*?)(<\/think>|$)/.exec(text);
  if (!m) return <Markdown text={text} />;
  const closed = m[2] === "</think>";
  const answer = text.slice(m[0].length);
  return (
    <View>
      <ThinkBox text={m[1]} thinking={streaming && !closed} />
      {answer.trim() ? <Markdown text={answer.replace(/^\s+/, "")} /> : null}
    </View>
  );
}
