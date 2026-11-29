import AsyncStorage from "@react-native-async-storage/async-storage";
import * as SecureStore from "expo-secure-store";
import { useEffect, useState } from "react";
import { Platform } from "react-native";
import type { ProviderId } from "@/lib/providers";

export type SavedKey = { providerId: ProviderId; key: string; model: string };
export type KeyState = { active: ProviderId | null; keys: Partial<Record<ProviderId, SavedKey>> };

const STORE_KEY = "ai-provider-keys.v1";
let state: KeyState = { active: null, keys: {} };
let loaded = false;
let loading: Promise<void> | null = null;
const listeners = new Set<() => void>();

const emit = () => listeners.forEach((l) => l());

async function readRaw(): Promise<string | null> {
  try {
    return Platform.OS === "web" ? await AsyncStorage.getItem(STORE_KEY) : await SecureStore.getItemAsync(STORE_KEY);
  } catch { return null; }
}

async function writeRaw(value: string) {
  try {
    if (Platform.OS === "web") await AsyncStorage.setItem(STORE_KEY, value);
    else await SecureStore.setItemAsync(STORE_KEY, value);
  } catch { /* abaikan */ }
}

function hydrate() {
  if (loaded) return Promise.resolve();
  if (!loading) {
    loading = readRaw().then((raw) => {
      if (raw) {
        try {
          const parsed = JSON.parse(raw) as KeyState;
          if (parsed && typeof parsed === "object" && parsed.keys) state = { active: parsed.active ?? null, keys: parsed.keys };
        } catch { /* data rusak, mulai kosong */ }
      }
      loaded = true;
      emit();
    });
  }
  return loading;
}

function commit(next: KeyState) {
  state = next;
  emit();
  void writeRaw(JSON.stringify(next));
}

export function saveKey(entry: SavedKey) {
  commit({ active: entry.providerId, keys: { ...state.keys, [entry.providerId]: entry } });
}

export function removeKey(id: ProviderId) {
  const keys = { ...state.keys };
  delete keys[id];
  const active = state.active === id ? ((Object.keys(keys)[0] as ProviderId | undefined) ?? null) : state.active;
  commit({ active, keys });
}

export function setActiveProvider(id: ProviderId) {
  if (state.keys[id]) commit({ ...state, active: id });
}

export function setProviderModel(id: ProviderId, model: string) {
  const entry = state.keys[id];
  if (entry) commit({ ...state, keys: { ...state.keys, [id]: { ...entry, model } } });
}

export function useKeyState(): KeyState & { ready: boolean } {
  const [snapshot, setSnapshot] = useState<KeyState>(state);
  const [ready, setReady] = useState(loaded);
  useEffect(() => {
    const listener = () => { setSnapshot(state); setReady(loaded); };
    listeners.add(listener);
    void hydrate().then(listener);
    return () => { listeners.delete(listener); };
  }, []);
  return { ...snapshot, ready };
}

export function activeEntry(s: KeyState): SavedKey | undefined {
  return s.active ? s.keys[s.active] : undefined;
}
