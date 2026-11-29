(() => {
  'use strict';

  const STORAGE_KEY = 'claude-local-reconstruction-state-v1';
  const DEFAULT_MODEL = 'Sonnet 4.6';
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
  const esc = value => String(value ?? '').replace(/[&<>"']/g, char => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[char]));
  const uid = () => `${Date.now().toString(36)}-${Math.random().toString(36).slice(2,8)}`;
  const timeLabel = date => {
    const d = new Date(date || Date.now());
    const now = new Date();
    if (d.toDateString() === now.toDateString()) return 'Today';
    const y = new Date(now); y.setDate(now.getDate() - 1);
    if (d.toDateString() === y.toDateString()) return 'Yesterday';
    return d.toLocaleDateString(undefined, {month:'short', day:'numeric'});
  };
  const detectProvider = key => {
    if (!key) return { name: 'None (Local Demo)', type: 'none' };
    if (key.startsWith('sk-ant-')) return { name: 'Anthropic (Claude)', type: 'anthropic' };
    if (key.startsWith('sk-or-v1-')) return { name: 'OpenRouter', type: 'openrouter' };
    if (key.startsWith('gsk_')) return { name: 'Groq', type: 'groq' };
    if (key.startsWith('AIza')) return { name: 'Google Gemini', type: 'gemini' };
    if (key.startsWith('pplx-')) return { name: 'Perplexity', type: 'perplexity' };
    if (key.startsWith('ds-')) return { name: 'DeepSeek', type: 'deepseek' };
    if (key.startsWith('sk-') || key.startsWith('sk-proj-')) return { name: 'OpenAI', type: 'openai' };
    return { name: 'OpenAI Compatible / Custom', type: 'openai' };
  };

  const paths = {
    plus:'<path d="M12 5v14M5 12h14"/>', search:'<circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/>',
    message:'<path d="M20 11.5a7.5 7.5 0 0 1-8 7.5 8.7 8.7 0 0 1-4-.9L4 20l1.5-3.4A7.1 7.1 0 0 1 4 11.5 7.5 7.5 0 0 1 12 4a7.5 7.5 0 0 1 8 7.5Z"/>',
    folder:'<path d="M3 7.5A1.5 1.5 0 0 1 4.5 6H10l2 2h7.5A1.5 1.5 0 0 1 21 9.5v8a1.5 1.5 0 0 1-1.5 1.5h-15A1.5 1.5 0 0 1 3 17.5z"/>',
    grid:'<rect x="4" y="4" width="6" height="6" rx="1"/><rect x="14" y="4" width="6" height="6" rx="1"/><rect x="4" y="14" width="6" height="6" rx="1"/><rect x="14" y="14" width="6" height="6" rx="1"/>',
    terminal:'<path d="m5 7 5 5-5 5M12 17h7"/>', monitor:'<rect x="3" y="4" width="18" height="13" rx="2"/><path d="M8 21h8M12 17v4"/>', settings:'<circle cx="12" cy="12" r="3"/><path d="m19.4 15 .1.1 1.2 1-1.5 2.6-1.5-.5a7.7 7.7 0 0 1-1.7 1l-.3 1.6h-3l-.3-1.6a7.7 7.7 0 0 1-1.7-1l-1.5.5-1.5-2.6 1.2-1a7.4 7.4 0 0 1 0-2l-1.2-1 1.5-2.6 1.5.5a7.7 7.7 0 0 1 1.7-1L12 7.3h3l.3 1.6a7.7 7.7 0 0 1 1.7 1l1.5',
    edit:'<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L8 18l-4 1 1-4Z"/>', menu:'<path d="M4 6h16M4 12h16M4 18h16"/>',
    sun:'<circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M4.9 4.9l1.4 1.4m11.4 11.4 1.4 1.4M2 12h2m16 0h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>', moon:'<path d="M20.5 14.3A8.5 8.5 0 0 1 9.7 3.5 8.5 8.5 0 1 0 20.5 14.3Z"/>',
    paperclip:'<path d="m8 12.5 7.4-7.4a3 3 0 0 1 4.2 4.2l-9.2 9.2a5 5 0 0 1-7.1-7.1l9.2-9.2"/>', send:'<path d="m22 2-7 20-4-9-9-4Z"/><path d="M22 2 11 13"/>', mic:'<rect x="9" y="2" width="6" height="13" rx="3"/><path d="M5 10v2a7 7 0 0 0 14 0v-2M12 19v3m-4 0h8"/>', globe:'<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/>',
    sparkle:'<path d="m12 3 1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8L12 3Z"/><path d="m19 16 .8 2.2L22 19l-2.2.8L19 22l-.8-2.2L16 19l2.2-.8L19 16Z"/>',
    book:'<path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H20v17H6.5A2.5 2.5 0 0 0 4 22Z"/><path d="M4 5.5v14A2.5 2.5 0 0 1 6.5 17H20"/>', calendar:'<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M16 3v4M8 3v4M3 10h18"/>', clock:'<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>', check:'<path d="m5 12 4 4L19 6"/>', copy:'<rect x="8" y="8" width="12" height="12" rx="2"/><path d="M16 8V5a2 2 0 0',
    arrow:'<path d="M5 12h14m-6-6 6 6-6 6"/>', chevron:'<path d="m6 9 6 6 6-6"/>', more:'<circle cx="5" cy="12" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/>', close:'<path d="m6 6 12 12M18 6 6 18"/>',
    thumbs:'<path d="M7 10v11H4a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2Zm0 0 5-8c2 0 3 2 2 4l-1 4h6a2 2 0 0 1 2 2l-1 7a2 2 0 0 1-2 2H7"/>',
    file:'<path d="M13 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V9Z"/><path d="M13 2v7h7M8 14h8M8 18h8"/>',
    code:'<path d="m8 8-4 4 4 4m8-8 4 4-4 4m-2-10-4 12"/>', people:'<path d="M16 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2M10 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8Zm10 10v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/>',
    help:'<circle cx="12" cy="12" r="9"/><path d="M9.6 9a2.5 2.5 0 1 1 4.3 1.7c-1.1 1-1.9 1.3-1.9 3M12 17h.01"/>', lock:'<rect x="4" y="10" width="16" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/>',
    link:'<path d="M10 13a5 5 0 0 0 7.1 0l2-2a5 5 0 0 0-7.1-7.1l-1.1 1.1M14 11a5 5 0 0 0-7.1 0l-2 2a5 5 0 0 0 7.1 7.1l1.1-1.1"/>',
    chart:'<path d="M4 19V5m0 14h17M8 15l3-4 3 2 5-7"/>', zap:'<path d="m13 2-3 9h7l-6 11 1-9H5Z"/>',
  };
  function icon(name, cls='') { return `<svg class="${cls}" viewBox="0 0 24 24" aria-hidden="true">${paths[name] || paths.sparkle}</svg>`; }
  const mark = `<svg viewBox="0 0 40 40" aria-hidden="true"><path d="M20 2.5 23.3 14.8 35 9.5 27.4 20l10.1 7.2-13.4-.4L20 39l-4.1-12.2-13.4.4L12.6 20 5 9.5l11.7 5.3L20 2.5Z" fill="currentColor"/></svg>`;
  $$('[data-icon]').forEach(el => { el.innerHTML = icon(el.dataset.icon); });

  const defaultState = () => ({
    theme: 'light', model: DEFAULT_MODEL, page: 'chat', activeChatId: null, chats: [], projects: [
      {id:'starter-project', name:'Getting started', description:'A place to organize related chats and reference material.', instructions:'Use this project to keep related work together.'}
    ], artifacts: [
      {id:'sample-brief', title:'Product brief', type:'Document', desc:'A short product strategy outline.', style:'notes'},
      {id:'sample-dashboard', title:'Monthly overview', type:'Chart', desc:'A visual snapshot of performance.', style:'chart'},
      {id:'sample-code', title:'Starter component', type:'Code', desc:'A small interactive UI example.', style:'code'}
    ], files: [], settings: {apiKey:'', extendedThinking:false, webSearch:false, notifications:true, haptics:true, memory:true, privacyMode:false}, settingsSection:'account'
  });
  let state;
  try { state = {...defaultState(), ...JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}')}; }
  catch { state = defaultState(); }
  state.settings = {...defaultState().settings, ...(state.settings || {})};
  state.chats = Array.isArray(state.chats) ? state.chats : [];
  state.projects = Array.isArray(state.projects) ? state.projects : defaultState().projects;
  state.artifacts = Array.isArray(state.artifacts) ? state.artifacts : defaultState().artifacts;

  function persist() { try { localStorage.setItem(STORAGE_KEY, JSON.stringify(state)); } catch (e) { console.warn('Local save unavailable', e); } }
  function setTheme(theme) { state.theme = theme; document.documentElement.dataset.theme = theme; const meta = $('meta[name="theme-color"]'); if (meta) meta.content = theme === 'dark' ? '#22211f' : '#f7f5f0'; persist(); }
  setTheme(state.theme || 'light');

  const view = $('#view');
  const modalRoot = $('#modalRoot');
  const filePicker = $('#filePicker');
  const pageTitles = {chat:'Claude', search:'Search', projects:'Projects', artifacts:'Artifacts', code:'Code', cowork:'Cowork', settings:'Settings'};
  function closeSidebar() { $('#sidebar').classList.remove('open'); $('#sidebarScrim').classList.remove('show'); }
  function openSidebar() { $('#sidebar').classList.add('open'); $('#sidebarScrim').classList.add('show'); }

  function render() {
    document.body.dataset.page = state.page;
    $('#pageTitle').textContent = pageTitles[state.page] || 'Claude';
    $('#pageContext').textContent = state.page === 'chat' && state.activeChatId ? (getActiveChat()?.title || '') : '';
    $('#modelLabel').textContent = state.model;
    $$('.nav-item[data-page]').forEach(btn => btn.classList.toggle('active', btn.dataset.page === state.page));
    renderRecents();
    switch (state.page) {
      case 'chat': renderChat(); break;
      case 'search': renderSearch(); break;
      case 'projects': renderProjects(); break;
      case 'artifacts': renderArtifacts(); break;
      case 'code': renderCode(); break;
      case 'cowork': renderCowork(); break;
      case 'settings': renderSettings(); break;
      default: state.page = 'chat'; renderChat();
    }
  }
  function getActiveChat() { return state.chats.find(chat => chat.id === state.activeChatId); }
  function renderRecents() {
    const list = $('#recentList');
    const chats = [...state.chats].sort((a,b) => (b.updatedAt || 0) - (a.updatedAt || 0)).slice(0, 9);
    if (!chats.length) { list.innerHTML = '<div class="recent-empty">Your recent chats will appear here.</div>'; return; }
    list.innerHTML = chats.map(chat => `<button class="recent-item ${chat.id === state.activeChatId ? 'selected':''}" data-chat="${esc(chat.id)}" title="${esc(chat.title)}">${icon('message')}<span class="recent-title">${esc(chat.title)}</span></button>`).join('');
    $$('.recent-item', list).forEach(btn => btn.addEventListener('click', () => openChat(btn.dataset.chat)));
  }

  function welcomeMarkup() {
    const hour = new Date().getHours();
    const greeting = hour < 12 ? 'Good morning.' : hour < 18 ? 'Good afternoon.' : 'Good evening.';
    return `<div class="welcome-block"><div class="welcome-mark">${mark}</div><h1 class="welcome-title">${greeting}<br>What can I help you with?</h1><p class="welcome-subtitle">A thought partner for the things that matter.</p></div>
      <div class="suggestion-grid">
        <button class="suggestion-card" data-prompt="Help me write a clear, thoughtful email about a project update."><strong>✎ &nbsp; Write something</strong><span>Draft, revise, or find the right words</span></button>
        <button class="suggestion-card" data-prompt="Help me understand a complex topic step by step."><strong>◉ &nbsp; Learn something</strong><span>Explore an idea or explain a concept</span></button>
        <button class="suggestion-card" data-prompt="Help me plan a project, including milestones and next steps."><strong>▦ &nbsp; Make a plan</strong><span>Turn a goal into a practical plan</span></button>
        <button class="suggestion-card" data-prompt="Help me brainstorm several creative approaches to a problem."><strong>✳ &nbsp; Brainstorm ideas</strong><span>Think through possibilities together</span></button>
      </div>`;
  }

  function renderChat() {
    const chat = getActiveChat();
    const messages = chat?.messages || [];
    view.innerHTML = `<div class="chat-view"><div class="chat-main">${messages.length ? `<div class="conversation" id="conversation">${messages.map((msg,i) => messageMarkup(msg,i)).join('')}</div>` : welcomeMarkup()}</div>
      ${composerMarkup()}<div class="disclaimer">Claude can make mistakes. Check important information. <span class="demo-disclaimer">· Local interface demo; responses are simulated.</span></div></div>`;
    bindComposer();
    $$('[data-prompt]').forEach(btn => btn.addEventListener('click', () => { const ta = $('#composerInput'); ta.value = btn.dataset.prompt; ta.focus(); autosize(ta); updateSendState(); }));
    bindMessageActions();
    const conv = $('#conversation'); if (conv) conv.scrollTop = conv.scrollHeight;
  }
  function messageMarkup(msg, index) {
    if (msg.role === 'user') return `<article class="message user"><div class="message-body">${esc(msg.text)}</div></article>`;
    return `<article class="message assistant"><div class="assistant-mark">${mark}</div><div><div class="message-body">${renderSimpleMarkdown(msg.text)}</div><div class="message-actions"><button data-copy="${index}" title="Copy response">${icon('copy')} Copy</button><button data-feedback="up" title="Helpful">${icon('thumbs')} </button><button data-feedback="down" title="Not helpful">↘</button></div></div></article>`;
  }
  function renderSimpleMarkdown(text) {
    let safe = esc(text);
    safe = safe.replace(/```([\s\S]*?)```/g, (_,code) => `<pre><code>${code.trim()}</code></pre>`);
    safe = safe.replace(/^### (.*)$/gm, '<h3>$1</h3>');
    safe = safe.replace(/^## (.*)$/gm, '<h3>$1</h3>');
    safe = safe.replace(/^[-*] (.*)$/gm, '<li>$1</li>');
    safe = safe.replace(/(<li>.*<\/li>\n?)+/g, '<ul>$&</ul>');
    safe = safe.replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>');
    safe = safe.replace(/`([^`]+)`/g, '<code>$1</code>');
    return safe.split(/\n\n+/).map(block => block.startsWith('<pre>') || block.startsWith('<h3>') || block.startsWith('<ul>') ? block : `<p>${block.replace(/\n/g,'<br>')}</p>`).join('');
  }
  function composerMarkup() {
    const files = (state.files || []).map((f,i) => `<div class="attachment-chip">${icon('file')}<span>${esc(f.name)}</span><button data-remove-file="${i}" aria-label="Remove file">×</button></div>`).join('');
    return `<div class="composer-wrap"><div class="composer"><div id="attachmentStrip" class="attachment-strip">${files}</div><textarea id="composerInput" rows="1" placeholder="Message Claude..." aria-label="Message Claude"></textarea><div class="composer-toolbar"><div class="toolbar-left"><button class="composer-icon" id="attachBtn" title="Add files">${icon('paperclip')}</button><button class="composer-icon" id="webSearchBtn" title="Web search" ${state.settings.webSearch?'class="active"':''}>${icon('globe')}</button><button class="composer-icon" id="thinkingBtn" title="Extended thinking" ${state.settings.extendedThinking?'class="active"':''}>${icon('sparkle')}</button><button class="composer-icon" id="voiceBtn" title="Voice input">${icon('mic')}</button></div><button class="composer-icon" id="sendBtn" title="Send message" disabled>${icon('send')}</button></div></div></div>`;
  }
  function autosize(el) { el.style.height = 'auto'; el.style.height = `${Math.min(el.scrollHeight,180)}px`; }
  function updateSendState() { const btn = $('#sendBtn'); const ta = $('#composerInput'); if (btn && ta) btn.disabled = !ta.value.trim() && !(state.files || []).length; }
  function bindComposer() {
    const ta = $('#composerInput'); if (!ta) return;
    ta.addEventListener('input', () => { autosize(ta); updateSendState(); });
    ta.addEventListener('keydown', e => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); sendMessage(); } });
    $('#sendBtn').addEventListener('click', sendMessage);
    $('#attachBtn').addEventListener('click', () => filePicker.click());
    $('#webSearchBtn').addEventListener('click', () => { state.settings.webSearch = !state.settings.webSearch; persist(); renderChat(); $('#composerInput')?.focus(); });
    $('#thinkingBtn').addEventListener('click', () => { state.settings.extendedThinking = !state.settings.extendedThinking; persist(); renderChat(); $('#composerInput')?.focus(); });
    $('#voiceBtn').addEventListener('click', startVoiceInput);
    $$('[data-remove-file]').forEach(btn => btn.addEventListener('click', () => { state.files.splice(Number(btn.dataset.removeFile),1); renderChat(); }));
    updateSendState();
  }
  filePicker.addEventListener('change', () => {
    const added = [...filePicker.files].map(file => ({name:file.name, size:file.size, type:file.type}));
    state.files = [...(state.files || []), ...added].slice(0,8); filePicker.value = ''; render();
  });
  function startVoiceInput() {
    const Recognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!Recognition) { toast('Voice input is not available in this browser.'); return; }
    const recognition = new Recognition(); recognition.lang = 'en-US'; recognition.interimResults = false;
    recognition.onresult = event => { const ta = $('#composerInput'); if (ta) { ta.value = `${ta.value}${ta.value ? ' ' : ''}${event.results[0][0].transcript}`; autosize(ta); updateSendState(); } };
    recognition.onerror = () => toast('Voice capture did not start.'); recognition.start(); toast('Listening… speak now.');
  }
  function sendMessage() {
    const ta = $('#composerInput'); if (!ta) return;
    const text = ta.value.trim(); const attached = state.files || [];
    if (!text && !attached.length) return;
    let chat = getActiveChat();
    if (!chat) {
      chat = {id:uid(), title: makeTitle(text || attached[0]?.name || 'New chat'), messages:[], createdAt:Date.now(), updatedAt:Date.now()};
      state.chats.unshift(chat); state.activeChatId = chat.id;
    }
    const composed = text + (attached.length ? `\n\n[Attached: ${attached.map(f=>f.name).join(', ')}]` : '');
    chat.messages.push({role:'user', text:composed, createdAt:Date.now()}); chat.updatedAt = Date.now();
    if (chat.messages.length === 1 && text) chat.title = makeTitle(text);
    state.files = []; persist(); render();
    const conversation = $('#conversation');
    if (conversation) conversation.insertAdjacentHTML('beforeend', `<article class="message assistant" id="typingIndicator"><div class="assistant-mark">${mark}</div><div class="typing-dots"><i></i><i></i><i></i></div></article>`);

    const apiKey = state.settings.apiKey?.trim();
    if (apiKey) {
      const provider = detectProvider(apiKey);
      let fetchUrl = '';
      let fetchHeaders = { 'Content-Type': 'application/json' };
      let fetchBody = {};

      if (provider.type === 'anthropic') {
        fetchUrl = 'https://api.anthropic.com/v1/messages';
        fetchHeaders['x-api-key'] = apiKey;
        fetchHeaders['anthropic-version'] = '2023-06-01';
        fetchHeaders['anthropic-dangerous-direct-browser-access'] = 'true';
        fetchBody = {
          model: state.model.includes('Opus') ? 'claude-3-5-opus-20241022' : state.model.includes('Haiku') ? 'claude-3-5-haiku-20241022' : 'claude-3-5-sonnet-20241022',
          max_tokens: 4000,
          messages: chat.messages.map(m => ({ role: m.role === 'user' ? 'user' : 'assistant', content: m.text }))
        };
      } else if (provider.type === 'gemini') {
        fetchUrl = `https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${apiKey}`;
        const contents = chat.messages.map(m => ({
          role: m.role === 'user' ? 'user' : 'model',
          parts: [{ text: m.text }]
        }));
        fetchBody = { contents };
      } else {
        if (provider.type === 'openrouter') {
          fetchUrl = 'https://openrouter.ai/api/v1/chat/completions';
          fetchHeaders['HTTP-Referer'] = window.location.origin;
          fetchHeaders['X-Title'] = 'Claude PWA Replica';
        } else if (provider.type === 'groq') {
          fetchUrl = 'https://api.groq.com/openai/v1/chat/completions';
        } else if (provider.type === 'deepseek') {
          fetchUrl = 'https://api.deepseek.com/chat/completions';
        } else if (provider.type === 'perplexity') {
          fetchUrl = 'https://api.perplexity.ai/chat/completions';
        } else {
          fetchUrl = 'https://api.openai.com/v1/chat/completions';
        }
        fetchHeaders['Authorization'] = `Bearer ${apiKey}`;
        
        let modelName = 'gpt-4o';
        if (provider.type === 'groq') modelName = 'llama-3.3-70b-versatile';
        else if (provider.type === 'deepseek') modelName = 'deepseek-chat';
        else if (provider.type === 'perplexity') modelName = 'sonar';
        else if (provider.type === 'openrouter') modelName = 'anthropic/claude-3.5-sonnet';

        fetchBody = {
          model: modelName,
          messages: chat.messages.map(m => ({ role: m.role === 'user' ? 'user' : 'assistant', content: m.text })),
          max_tokens: 4000
        };
      }

      fetch(fetchUrl, {
        method: 'POST',
        headers: fetchHeaders,
        body: JSON.stringify(fetchBody)
      })
      .then(res => {
        console.log('API Response Status:', res.status);
        if (!res.ok) {
          return res.json().then(err => { throw new Error(err.error?.message || err.message || `API error ${res.status}`); }).catch(() => { throw new Error(`API error ${res.status}`); });
        }
        return res.json();
      })
      .then(data => {
        console.log('API Response Data:', data);
        let replyText = 'No response from API.';
        if (provider.type === 'anthropic') {
          replyText = data.content?.[0]?.text || 'No response from API.';
        } else if (provider.type === 'gemini') {
          replyText = data.candidates?.[0]?.content?.parts?.[0]?.text || 'No response from API.';
        } else {
          replyText = data.choices?.[0]?.message?.content || 'No response from API.';
        }
        const active = getActiveChat(); if (!active || active.id !== chat.id) return;
        active.messages.push({role:'assistant', text:replyText, createdAt:Date.now()});
        active.updatedAt = Date.now(); persist(); render();
      })
      .catch(err => {
        console.error('API Error:', err);
        const active = getActiveChat(); if (!active || active.id !== chat.id) return;
        active.messages.push({role:'assistant', text:`**API Error (${provider.name}):** ${err.message}\n\nPlease check your API key in Settings.`, createdAt:Date.now()});
        active.updatedAt = Date.now(); persist(); render();
      });
    } else {
      const delay = state.settings.extendedThinking ? 1050 : 560;
      setTimeout(() => {
        const active = getActiveChat(); if (!active || active.id !== chat.id) return;
        const response = localResponse(text || 'Please review the attached file.', attached);
        active.messages.push({role:'assistant', text:response, createdAt:Date.now()}); active.updatedAt = Date.now(); persist(); render();
      }, delay);
    }
  }
  function makeTitle(text) { const normalized = String(text).replace(/\s+/g,' ').trim(); return normalized.length > 42 ? normalized.slice(0,39) + '…' : normalized || 'New chat'; }
  function localResponse(prompt, files) {
    const t = String(prompt || '').toLowerCase();
    const fileText = files?.length ? `\n\nI can see the attachment names (${files.map(f=>f.name).join(', ')}), but this offline build does not parse file contents.` : '';
    const localNote = '\n\n---\n*This is a local demo response, not a reply generated by Claude’s hosted models.*';
    if (/^(hi|hello|hey|halo|hai|pagi|selamat pagi|selamat siang|selamat malam)\b/.test(t)) return `Hello! What would you like to work on today?${localNote}`;
    if (/\b(translate|terjemah|translate to|artikan)\b/.test(t)) return `I can help with translation structure, tone, and terminology. In this local build, I cannot call a hosted language model, so the actual translation needs to be supplied by an AI backend.\n\nFor a good translation workflow, specify the source text, target language, audience, and whether you prefer a literal or natural translation.`;
    if (/\b(code|javascript|python|function|bug|error|program|html|css|sql)\b/.test(t)) return `I can help reason through implementation details. A useful first pass is:\n\n1. **Define the expected behaviour** and the inputs/outputs.\n2. **Reproduce the issue** with the smallest example.\n3. **Check edge cases** and error handling.\n4. **Add a focused test** before changing more code.\n\nShare the code snippet and the error you are seeing.`;
    if (/\b(plan|project|roadmap|jadwal|rencana|milestone)\b/.test(t)) return `A practical way to structure this is:\n\n### 1. Define the outcome\nWrite one measurable result and a clear definition of done.\n\n### 2. Break the work into phases\n- Discovery and requirements\n- First working version\n- Review and iteration\n- Release and follow-up\n\n### 3. Assign ownership\nGive each milestone one owner and a clear deadline.`;
    if (/\b(write|email|draft|message|memo|surat)\b/.test(t)) return `I can help shape the draft. A strong starting structure is:\n\n- **Purpose:** state the reason for writing in the first sentence.\n- **Context:** include only the background the reader needs.\n- **Request or next step:** make the action, owner, and timing explicit.\n- **Close:** keep the tone warm and direct.\n\nShare the audience and the core message.`;
    return `I’ve saved your message in this local conversation.\n\nThis reconstruction includes the interface and local interaction flows, but it is not connected to Anthropic’s private conversation services. To get an actual model-generated answer, the deployment needs an authorized API/backend connection.\n\nFor this prompt, the next useful step is to clarify the outcome you need, any constraints, and the context.`;
  }
  function bindMessageActions() {
    $$('[data-copy]').forEach(btn => btn.addEventListener('click', () => {
      const chat = getActiveChat(); const msg = chat?.messages?.[Number(btn.dataset.copy)]; if (msg) { navigator.clipboard?.writeText(msg.text).then(()=>toast('Copied to clipboard')).catch(()=>toast('Clipboard access unavailable')); }
    }));
    $$('[data-feedback]').forEach(btn => btn.addEventListener('click', () => toast('Feedback saved for this local demo.')));
  }
  function openChat(id) { state.activeChatId = id; state.page = 'chat'; persist(); closeSidebar(); render(); }
  function newChat() { state.page = 'chat'; state.activeChatId = null; state.files = []; persist(); closeSidebar(); render(); setTimeout(()=>$('#composerInput')?.focus(),40); }

  function renderSearch() {
    view.innerHTML = `<div class="page-wrap"><div class="page-heading"><div><h1>Search</h1><p>Find a conversation by title or message content.</p></div></div><div class="search-box">${icon('search')}<input id="chatSearchInput" type="search" placeholder="Search your chats..." autocomplete="off"></div><div class="filter-row"><button class="filter-chip active" data-search-filter="all">All</button><button class="filter-chip" data-search-filter="projects">Projects</button></div><div id="searchResults"></div></div>`;
    const input = $('#chatSearchInput'); const results = $('#searchResults'); let filter = 'all';
    function update() {
      const q = input.value.trim().toLowerCase();
      const hits = state.chats.filter(chat => filter !== 'projects' && (!q || chat.title.toLowerCase().includes(q) || chat.messages.some(m=>m.text.toLowerCase().includes(q))));
      if (!q) { results.innerHTML = `<div class="empty-state"><div class="empty-symbol">⌕</div><h3>Search your conversations</h3><p>Start typing to find messages and chats saved in this browser.</p></div>`; return; }
      results.innerHTML = hits.length ? hits.map(chat => `<div class="list-row" data-open-chat="${esc(chat.id)}"><div class="row-icon">${icon('message')}</div><div class="row-copy"><strong>${esc(chat.title)}</strong><small>${esc(chat.messages.at(-1)?.text || 'No messages')}</small></div><time>${timeLabel(chat.updatedAt)}</time></div>`).join('') : `<div class="empty-state"><div class="empty-symbol">⌕</div><h3>No results found</h3><p>Try a different search term.</p></div>`;
      $$('[data-open-chat]', results).forEach(row=>row.addEventListener('click',()=>openChat(row.dataset.openChat)));
    }
    input.addEventListener('input', update);
    $$('[data-search-filter]').forEach(btn=>btn.addEventListener('click',()=>{filter=btn.dataset.searchFilter; $$('[data-search-filter]').forEach(x=>x.classList.toggle('active',x===btn)); update();}));
    update(); setTimeout(()=>input.focus(),60);
  }

  function renderProjects() {
    view.innerHTML = `<div class="page-wrap"><div class="page-heading"><div><h1>Projects</h1><p>Keep chats, files, and instructions together in one workspace.</p></div><button class="primary-btn" id="createProjectBtn">${icon('plus')} New project</button></div><div class="card-grid">${state.projects.map(project=>`<article class="surface-card interactive" data-project="${esc(project.id)}"><div class="card-icon">${icon('folder')}</div><h3>${esc(project.name)}</h3><p>${esc(project.description || '')}</p></article>`).join('')}</div></div>`;
    $('#createProjectBtn').addEventListener('click', showCreateProject);
    $$('[data-project]').forEach(card=>card.addEventListener('click',()=>showProjectDetail(card.dataset.project)));
  }
  function showCreateProject() {
    showModal('Create a project', `<p>Give your workspace a name and a little context. You can edit these details later.</p><label class="field-label">Project name</label><input id="projectName" class="modal-input" maxlength="80" placeholder="e.g. Website redesign"><label class="field-label">Description</label><textarea id="projectDesc" class="modal-textarea" placeholder="What are you working on?"></textarea>`,`<button class="secondary-btn" data-modal-close>Cancel</button><button class="primary-btn" id="saveProject">Create</button>`);
    $('#saveProject').addEventListener('click',()=>{ const name=$('#projectName').value.trim(); if(!name){toast('Enter a project name first.');return;} state.projects.unshift({id:uid(),name,description:$('#projectDesc').value.trim(),instructions:'',chats:[],createdAt:Date.now()}); persist(); closeModal(); render(); toast('Project created.'); });
  }
  function showProjectDetail(id) {
    const project = state.projects.find(p=>p.id===id); if(!project)return;
    view.innerHTML = `<div class="page-wrap"><div class="page-heading"><button class="quiet-btn" id="backProjects">← Projects</button><button class="quiet-btn" id="projectMore">${icon('more')} More</button></div><div class="project-hero"><div class="card-icon">${icon('folder')}</div><div><h1>${esc(project.name)}</h1><p>${esc(project.description || 'Your project workspace')}</p></div></div><div class="project-actions"><button class="primary-btn" id="projectNewChat">${icon('plus')} New chat</button><button class="secondary-btn" id="editInstructions">Instructions</button><button class="secondary-btn" id="addKnowledge">${icon('file')} Add knowledge</button></div><div class="list-row-group">${(project.chats||[]).map(cid=>{const c=state.chats.find(x=>x.id===cid);return c?`<div class="list-row" data-open-chat="${esc(c.id)}"><div class="row-icon">${icon('message')}</div><div class="row-copy"><strong>${esc(c.title)}</strong></div></div>`:''}).join('')}</div></div>`;
    $('#backProjects').addEventListener('click',()=>renderProjects());
    $('#editInstructions').addEventListener('click',()=>{ showModal('Project instructions',`<p>Set instructions that apply to chats in this project.</p><textarea class="modal-textarea" id="instructionsInput">${esc(project.instructions||'')}</textarea>`,`<button class="secondary-btn" data-modal-close>Cancel</button><button class="primary-btn" id="saveInstructions">Save</button>`); $('#saveInstructions').addEventListener('click',()=>{project.instructions=$('#instructionsInput').value.trim();persist();closeModal();toast('Instructions saved.');}); });
    $('#projectNewChat').addEventListener('click',()=>{ const chat={id:uid(),title:'New project chat',messages:[],createdAt:Date.now(),updatedAt:Date.now(),projectId:id};state.chats.unshift(chat);project.chats=[...(project.chats||[]),chat.id];state.activeChatId=chat.id;state.page='chat';persist();render(); });
    $('#addKnowledge').addEventListener('click',()=>{filePicker.click();toast('Choose files to attach them in a new chat, or add project knowledge in the full service.');});
    $('#projectMore').addEventListener('click',()=>{ showModal('Project options',`<p>Manage this local project workspace.</p>`,`<button class="secondary-btn" data-modal-close>Close</button><button class="danger-btn" id="deleteProject">Delete project</button>`); $('#deleteProject').addEventListener('click',()=>{state.projects=state.projects.filter(p=>p.id!==id);persist();closeModal();renderProjects();}); });
    $$('[data-open-chat]').forEach(row=>row.addEventListener('click',()=>openChat(row.dataset.openChat)));
  }

  function artifactPreview(style) {
    if (style==='chart') return `<div class="artifact-preview chart"><svg viewBox="0 0 300 122"><path d="M24 97H278M24 20V97" stroke="#9c9b8e" stroke-opacity=".5" fill="none"/><path d="M28 82 75 63 116 72 162 39 207 52 267 24" fill="none" stroke="#718b78" stroke-width="3" stroke-linecap="round"/><path d="M28 82 75 63 116 72 162 39 207 52 267 24V97H28Z" fill="#8fa695" fill-opacity=".18"/><circle cx="267" cy="24" r="4" fill="#718b78"/></svg></div>`;
    if (style==='code') return `<div class="artifact-preview code"><div style="padding:16px;color:#e8e1d4;font:10px/1.8 ui-monospace,monospace"><span style="color:#c68f70">const</span> <span style="color:#a9c3a2">hello</span> = () =&gt; {<br>&nbsp;&nbsp;<span style="color:#c9a5c9">return</span> "Hello, world";<br>};<br><span style="color:#8ca89c">// ready to build</span></div></div>`;
    return `<div class="artifact-preview notes"><div style="padding:18px 20px;color:#514a40"><div style="height:5px;width:34%;background:#b6a18b;border-radius:4px;margin-bottom:13px"></div><div style="height:4px;width:70%;background:#c8b9a7;border-radius:4px;margin-bottom:8px"></div><div style="height:4px;width:61%;background:#d0c2b2;border-radius:4px;margin-bottom:8px"></div><div style="height:4px;width:50%;background:#d0c2b2;border-radius:4px"></div></div></div>`;
  }
  function renderArtifacts() {
    view.innerHTML = `<div class="page-wrap"><div class="page-heading"><div><h1>Artifacts</h1><p>Explore interactive content and files created in conversations.</p></div><button class="secondary-btn" id="artifactCreate">${icon('plus')} New artifact</button></div><div class="search-box">${icon('search')}<input id="artifactSearch" placeholder="Search artifacts..." type="search"></div><div class="filter-row"><button class="filter-chip active" data-artifact-filter="all">All</button><button class="filter-chip" data-artifact-filter="Document">Documents</button><button class="filter-chip" data-artifact-filter="Chart">Charts</button><button class="filter-chip" data-artifact-filter="Code">Code</button></div><div class="card-grid" id="artifactGrid">${artifactCards(state.artifacts)}</div></div>`;
    $('#artifactCreate').addEventListener('click',()=>{ showModal('Create an artifact',`<p>Start a new local artifact. In the original service, artifacts are created by a conversation or a tool.</p><label class="field-label">Title</label><input id="artifactTitle" class="modal-input" placeholder="Artifact title"><label class="field-label">Type</label><select id="artifactType" class="modal-input"><option>Document</option><option>Chart</option><option>Code</option></select>`,`<button class="secondary-btn" data-modal-close>Cancel</button><button class="primary-btn" id="saveArtifact">Create</button>`); $('#saveArtifact').addEventListener('click',()=>{const title=$('#artifactTitle').value.trim();if(!title){toast('Enter a title.');return;} state.artifacts.unshift({id:uid(),title,type:$('#artifactType').value,desc:'A new local artifact.',style:$('#artifactType').value.toLowerCase()}); persist(); closeModal(); render(); }); });
    const search=$('#artifactSearch'); let filter='all';
    function update(){const q=search.value.toLowerCase();const list=state.artifacts.filter(a=>(filter==='all'||a.type===filter)&&(!q||`${a.title} ${a.desc}`.toLowerCase().includes(q)));$('#artifactGrid').innerHTML=artifactCards(list); bindArtifactCards();}
    search.addEventListener('input',update); $$('[data-artifact-filter]').forEach(btn=>btn.addEventListener('click',()=>{filter=btn.dataset.artifactFilter;$$('[data-artifact-filter]').forEach(b=>b.classList.toggle('active',b===btn));update();})); bindArtifactCards();
  }
  function artifactCards(list) { return list.map(a=>`<article class="surface-card interactive" data-artifact="${esc(a.id)}">${artifactPreview(a.style)}<h3>${esc(a.title)}</h3><p>${esc(a.desc)}</p><span class="badge-text">${esc(a.type)}</span></article>`).join('') || `<div class="empty-state"><div class="empty-symbol">▧</div><h3>No artifacts found</h3><p>Try another search or create a new artifact.</p></div>`; }
  function bindArtifactCards() { $$('[data-artifact]').forEach(card=>card.addEventListener('click',()=>{const a=state.artifacts.find(x=>x.id===card.dataset.artifact); if(a) showModal(a.title,`${artifactPreview(a.style)}<p>${esc(a.desc)}</p><p>This is sample content stored only in this browser.</p>`,`<button class="secondary-btn" data-modal-close>Close</button><button class="danger-btn" id="deleteArtifact">Delete</button>`); $('#deleteArtifact').addEventListener('click',()=>{state.artifacts=state.artifacts.filter(x=>x.id!==a.id);persist();closeModal();render();}); })); }

  function renderCode() {
    view.innerHTML = `<div class="page-wrap"><div class="page-heading"><div><h1>Code</h1><p>Work with repositories, development sessions, and cloud environments.</p></div><button class="primary-btn" id="newCodeSession">${icon('plus')} New session</button></div><div class="template-bar"><div><strong>Connect GitHub</strong><span>Connect a repository to start a Code session. This local demo does not support remote connections.</span></div><button class="secondary-btn" id="connectGithub">Connect</button></div></div>`;
    $('#newCodeSession').addEventListener('click',()=>{ showModal('Start a Code session',`<p>A remote development environment is required for a real session.</p><label class="field-label">Session name</label><input class="modal-input" id="codeSessionName" placeholder="e.g. Fix login flow">`,`<button class="secondary-btn" data-modal-close>Cancel</button><button class="primary-btn" id="createCodeSession">Start</button>`); $('#createCodeSession').addEventListener('click',()=>{toast('Code sessions require a connected remote environment.');closeModal();}); });
    $('#connectGithub').addEventListener('click',()=>showModal('Connect GitHub',`<p>Repository access is handled through Anthropic's authenticated connector flow. This offline build cannot request or store GitHub credentials.</p>`,`<button class="primary-btn" data-modal-close>Close</button>`));
  }
  function renderCowork() {
    view.innerHTML = `<div class="page-wrap"><div class="page-heading"><div><h1>Cowork</h1><p>Delegate multi-step work and keep an eye on tasks as they run.</p></div><button class="primary-btn" id="coworkNew">${icon('plus')} New task</button></div><div class="template-bar"><div><strong>Work with Claude across your desktop</strong><span>Connect a remote device to let Claude work with files and applications.</span></div><button class="secondary-btn" id="coworkConnect">Connect</button></div><div class="list-row-group"><div class="list-row"><div class="row-icon">${icon('terminal')}</div><div class="row-copy"><strong>No active tasks</strong><small>Tasks will appear here when you start a Cowork session.</small></div></div></div></div>`;
    $('#coworkNew').addEventListener('click',()=>{ showModal('Create a Cowork task',`<p>Describe the outcome and the work you would like Claude to take care of.</p><label class="field-label">Task</label><textarea id="coworkTaskText" class="modal-textarea" placeholder="What should be done?"></textarea><label class="field-label">When</label><select id="coworkWhen" class="modal-input"><option>Run now</option></select>`,`<button class="secondary-btn" data-modal-close>Cancel</button><button class="primary-btn" id="createCowork">Start</button>`); $('#createCowork').addEventListener('click',()=>{toast('Cowork requires a connected device.');closeModal();}); });
    $('#coworkConnect').addEventListener('click',()=>showModal('Connect a device',`<p>Cowork requires a signed-in Claude account and an authorized device or computer session. That service is not included in this offline reconstruction.</p>`,`<button class="primary-btn" data-modal-close>Close</button>`));
  }

  const settingSections = [
    ['account','Account'],['capabilities','Capabilities'],['connectors','Connectors'],['notifications','Notifications'],['appearance','Appearance'],['privacy','Privacy'],['claude-code','Claude Code'],['help','Help']
  ];
  function renderSettings() {
    const section = settingSections.some(s=>s[0]===state.settingsSection) ? state.settingsSection : 'account';
    const sectionMarkup = settingsSectionMarkup(section);
    view.innerHTML = `<div class="page-wrap"><div class="page-heading"><div><h1>Settings</h1><p>Manage your account and application preferences.</p></div></div><div class="settings-layout"><nav class="settings-nav">${settingSections.map(([id,label])=>`<button data-settings-section="${id}" class="${id===section?'active':''}">${label}</button>`).join('')}</nav><div class="settings-content">${sectionMarkup}</div></div></div>`;
    $$('[data-settings-section]').forEach(btn=>btn.addEventListener('click',()=>{state.settingsSection=btn.dataset.settingsSection;persist();renderSettings();}));
    bindSettingsControls();
  }
  function settingsSectionMarkup(section) {
    const rows = (items) => items.map(item=>`<div class="setting-row"><div class="setting-copy"><strong>${item.title}</strong><small>${item.desc}</small></div>${item.control}</div>`).join('');
    if (section==='account') {
      const provider = detectProvider(state.settings.apiKey);
      return `<h2>Account</h2><p>Personal information and subscription details.</p>${rows([
        {title:'API Key & Provider',desc:`Enter any AI provider API key. Detected provider: <strong id="providerBadge" style="color:var(--accent-color, #cc785c)">${esc(provider.name)}</strong>`,control:`<input type="password" class="setting-input" id="apiKeyInput" value="${esc(state.settings.apiKey)}" placeholder="sk-... or AIza... or gsk_...">`},
        {title:'Signed in as',desc:'This reconstruction uses a local demo profile.',control:'<span class="badge-text">Local account</span>'},
        {title:'Plan',desc:'The original app provides plan and billing management.',control:'<button class="secondary-btn" data-account-action="plan">View plans</button>'},
        {title:'Sign out',desc:'Clear the local demo profile and saved conversations.',control:'<button class="danger-btn" id="localReset">Reset local data</button>'}
      ])}`;
    }
    if (section==='capabilities') return `<h2>Capabilities</h2><p>Choose which features are available during conversations.</p>${rows([
      {title:'Web search',desc:'Allow the assistant to look up current information. Requires a connected service.',control:toggleButton('webSearch')},
      {title:'Extended thinking',desc:'Use more time for complex problems. Simulated in this local build.',control:toggleButton('extendedThinking')},
      {title:'Memory',desc:'Keep preferences and context between conversations in the original service.',control:toggleButton('memory')},
      {title:'File uploads',desc:'Attach local files to a conversation. File contents are not processed here.',control:'<button class="secondary-btn" id="testUpload">Choose files</button>'}
    ])}`;
    if (section==='connectors') return `<h2>Connectors</h2><p>Connect services so Claude can work with your tools and information.</p><div class="surface-card" style="margin-bottom:13px"><h3>Available connectors</h3><p>Connector authorization requires an authenticated Claude organization.</p></div>${['Google Calendar','Google Drive','GitHub','Slack','Notion'].map(name=>`<div class="setting-row"><div class="setting-copy"><strong>${name}</strong><small>Connect your ${name} account.</small></div><button class="secondary-btn" data-connector="${name}">Connect</button></div>`).join('')}`;
    if (section==='notifications') return `<h2>Notifications</h2><p>Choose which updates you receive from the app.</p>${rows([
      {title:'Push notifications',desc:'Get notified about replies and activity.',control:toggleButton('notifications')},
      {title:'Haptic feedback',desc:'Use vibration for supported interface interactions.',control:toggleButton('haptics')},
      {title:'Code notifications',desc:'Updates for remote Code sessions.',control:'<button class="secondary-btn" data-account-action="notifications">Manage</button>'}
    ])}`;
    if (section==='appearance') return `<h2>Appearance</h2><p>Adjust how Claude looks on this device.</p>${rows([
      {title:'Theme',desc:'Choose a light or dark interface.',control:`<select class="setting-select" id="themeSelect"><option value="light" ${state.theme==='light'?'selected':''}>Light</option><option value="dark" ${state.theme==='dark'?'selected':''}>Dark</option></select>`},
      {title:'Accent',desc:'Warm accent colour used for highlights.',control:'<span class="badge-text">Terracotta</span>'},
      {title:'Interface density',desc:'The reconstruction uses a compact mobile-first layout.',control:'<span class="badge-text">Default</span>'}
    ])}`;
    if (section==='privacy') return `<h2>Privacy</h2><p>Control local data and privacy-related preferences.</p>${rows([
      {title:'Privacy mode',desc:'Keep new conversations in this browser only. No remote service is connected.',control:toggleButton('privacyMode')},
      {title:'Clear chat history',desc:'Remove conversations saved in this browser.',control:'<button class="danger-btn" id="clearChats">Clear history</button>'},
      {title:'Data controls',desc:'Anthropic account privacy controls are not available in this local replica.',control:'<span class="badge-text">Unavailable offline</span>'}
    ])}`;
    if (section==='claude-code') return `<h2>Claude Code</h2><p>Configure remote development sessions and permissions.</p>${rows([
      {title:'Code sessions',desc:'Connect a repository and an authorized remote environment to enable sessions.',control:'<button class="secondary-btn" data-page-link="code">Open Code</button>'},
      {title:'Permission mode',desc:'Session permissions are managed by the remote Code environment.',control:'<span class="badge-text">Not connected</span>'},
      {title:'Notifications',desc:'Remote session notifications.',control:toggleButton('notifications')}
    ])}`;
    return `<h2>Help</h2><p>Product support and legal information.</p>${rows([
      {title:'Help center',desc:'The original app links to support resources.',control:'<button class="secondary-btn" data-account-action="help">Open help</button>'},
      {title:'About this reconstruction',desc:'Interface and local interactions reconstructed from the supplied Android APK.',control:'<span class="badge-text">Build 1.0.0</span>'},
      {title:'Backend status',desc:'Not connected to Anthropic services.',control:'<span class="badge-text">Offline demo</span>'}
    ])}`;
  }
  function toggleButton(key) { return `<button class="toggle ${state.settings[key]?'on':''}" data-toggle-setting="${key}" aria-label="Toggle ${key}"><span></span></button>`; }
  function bindSettingsControls() {
    $$('[data-toggle-setting]').forEach(btn=>btn.addEventListener('click',()=>{const key=btn.dataset.toggleSetting;state.settings[key]=!state.settings[key];persist();renderSettings();}));
    $('#apiKeyInput')?.addEventListener('input',e=>{
      state.settings.apiKey=e.target.value.trim();
      persist();
      const badge = $('#providerBadge');
      if (badge) {
        const p = detectProvider(state.settings.apiKey);
        badge.textContent = p.name;
      }
    });
    $('#themeSelect')?.addEventListener('change',e=>{setTheme(e.target.value);renderSettings();});
    $('#localReset')?.addEventListener('click',()=>{ showModal('Reset local data?',`<p>This removes chats, projects, and preferences saved by this demo in this browser.</p>`,`<button class="secondary-btn" data-modal-close>Cancel</button><button class="danger-btn" id="confirmReset">Reset</button>`); $('#confirmReset').addEventListener('click',()=>{localStorage.removeItem(STORAGE_KEY);state=defaultState();persist();closeModal();render();}); });
    $('#clearChats')?.addEventListener('click',()=>{ showModal('Clear chat history?',`<p>All conversations saved in this browser will be deleted.</p>`,`<button class="secondary-btn" data-modal-close>Cancel</button><button class="danger-btn" id="confirmClearChats">Clear history</button>`); $('#confirmClearChats').addEventListener('click',()=>{state.chats=[];state.activeChatId=null;persist();closeModal();render();}); });
    $('#testUpload')?.addEventListener('click',()=>filePicker.click());
    $$('[data-connector]').forEach(btn=>btn.addEventListener('click',()=>showModal(`Connect ${btn.dataset.connector}`,`<p>Connector sign-in is handled by the original Claude account service. No credentials are requested or stored by this offline reconstruction.</p>`,`<button class="primary-btn" data-modal-close>Close</button>`)));
    $$('[data-account-action]').forEach(btn=>btn.addEventListener('click',()=>toast('This account feature requires the original Claude service.')));
    $$('[data-page-link]').forEach(btn=>btn.addEventListener('click',()=>navigate(btn.dataset.pageLink)));
  }

  function showModal(title, body, actions) {
    modalRoot.innerHTML = `<div class="modal-backdrop" id="modalBackdrop"><section class="modal" role="dialog" aria-modal="true" aria-label="${esc(title)}"><div class="modal-head"><h2>${esc(title)}</h2><button class="icon-btn" data-modal-close aria-label="Close">${icon('close')}</button></div><div class="modal-body">${body}</div><div class="modal-actions">${actions || '<button class="primary-btn" data-modal-close>Close</button>'}</div></section></div>`;
    $$('[data-modal-close]', modalRoot).forEach(btn=>btn.addEventListener('click',closeModal));
    $('#modalBackdrop').addEventListener('click',e=>{if(e.target.id==='modalBackdrop')closeModal();});
    const first = $('.modal-input, .modal-textarea',modalRoot); setTimeout(()=>first?.focus(),20);
  }
  function closeModal() { modalRoot.innerHTML=''; }
  function toast(message) { const old=$('.toast'); if(old)old.remove(); const el=document.createElement('div');el.className='toast';el.textContent=message;document.body.appendChild(el);setTimeout(()=>el.remove(),2500); }
  function showModelPicker() {
    const models=[['Opus 4.5','Most capable for complex tasks and deep reasoning.'],['Sonnet 4.6','Balanced performance for everyday work.'],['Haiku 4.5','Fast responses for simpler tasks.']];
    showModal('Choose a model',`<p>Select the model for this local interface. Model selection does not connect to an inference service.</p>${models.map(([name,desc])=>`<div class="model-option ${state.model===name?'selected':''}" data-model="${esc(name)}"><div class="model-dot"></div><div><strong>${esc(name)}</strong><small>${esc(desc)}</small></div><span class="radio-dot"></span></div>`).join('')}`,`<button class="secondary-btn" data-modal-close>Close</button>`);
    $$('[data-model]').forEach(row=>row.addEventListener('click',()=>{state.model=row.dataset.model;persist();closeModal();render();}));
  }
  function showAccountMenu() {
    showModal('Local account',`<div style="display:flex;align-items:center;gap:11px;margin:8px 0 15px"><div class="avatar" style="width:38px;height:38px">U</div><div><strong style="font-size:12px">Local account</strong><p style="margin:3px 0 0">Free plan · Demo profile</p></div></div><p>This profile stores data only in this browser. No account is signed in.</p>`,`<button class="secondary-btn" data-modal-close>Close</button>`);
  }
  function navigate(page) { state.page=page; if(page!=='chat')state.activeChatId=null; persist(); closeSidebar(); render(); }

  // Global event bindings
  $$('.nav-item[data-page]').forEach(btn=>btn.addEventListener('click',()=>navigate(btn.dataset.page)));
  $('#newChatBtn').addEventListener('click',newChat); $('#newChatTop').addEventListener('click',newChat);
  $('#openSidebar').addEventListener('click',openSidebar); $('#closeSidebar').addEventListener('click',closeSidebar); $('#sidebarScrim').addEventListener('click',closeSidebar);
  $('#modelTrigger').addEventListener('click',showModelPicker);
  $('#themeToggle').addEventListener('click',()=>setTheme(state.theme==='dark'?'light':'dark'));
  $('#accountButton').addEventListener('click',showAccountMenu); $('#accountButton').addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' ')showAccountMenu();});
  $('#recentMore').addEventListener('click',()=>showModal('Recent chats',`<p>Your chats are saved locally. Use Search to find a conversation by its title or message content.</p>`,`<button class="primary-btn" data-modal-close>Close</button>`));
  document.addEventListener('keydown',e=>{
    if(e.key==='Escape'){closeModal();closeSidebar();}
    if((e.metaKey||e.ctrlKey)&&e.key.toLowerCase()==='k'){e.preventDefault();newChat();}
    if((e.metaKey||e.ctrlKey)&&e.key.toLowerCase()==='f'){e.preventDefault();navigate('search');}
  });
  if ('serviceWorker' in navigator && location.protocol !== 'file:') window.addEventListener('load',()=>navigator.serviceWorker.register('./sw.js').catch(()=>{}));

  render();
})();