import { useEffect, useRef, useState } from 'react';
import { Bot, Send, ShieldCheck, X, Minimize2, User as UserIcon, GripHorizontal, Sparkles } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';

const QUICK_PROMPTS = [
  'What data do I have?',
  'What is my remaining privacy budget?',
  'Who has access to my personal data?',
  'Summarize my recent audit activity',
];

const BUTTON_SIZE = 62;
const MARGIN = 16;

function clampPosition(x, y) {
  const maxX = Math.max(MARGIN, window.innerWidth - BUTTON_SIZE - MARGIN);
  const maxY = Math.max(MARGIN, window.innerHeight - BUTTON_SIZE - MARGIN);
  return {
    x: Math.min(Math.max(MARGIN, x), maxX),
    y: Math.min(Math.max(MARGIN, y), maxY),
  };
}

export default function FloatingAiAssistant() {
  const { refreshProfile } = useAuth();
  const [isOpen, setIsOpen] = useState(false);
  const [position, setPosition] = useState(() =>
    clampPosition(
      typeof window !== 'undefined' ? window.innerWidth - BUTTON_SIZE - 24 : 1000,
      typeof window !== 'undefined' ? window.innerHeight - BUTTON_SIZE - 24 : 600
    )
  );
  const [isDragging, setIsDragging] = useState(false);

  const [messages, setMessages] = useState([
    {
      role: 'assistant',
      text: 'Hello! I am your AI Privacy Assistant. Ask me about your encrypted datasets, remaining Differential Privacy (ε) budget, active access policies, or audit history.',
      meta: 'Output Leak Filter Active',
    },
  ]);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);

  const dragRef = useRef({
    active: false,
    startPointerX: 0,
    startPointerY: 0,
    startPosX: 0,
    startPosY: 0,
    moved: false,
  });
  const messagesEndRef = useRef(null);

  useEffect(() => {
    const onResize = () => {
      setPosition((prev) => clampPosition(prev.x, prev.y));
    };
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  useEffect(() => {
    if (isOpen) {
      messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, isOpen]);

  useEffect(() => {
    const handlePointerMove = (e) => {
      if (!dragRef.current.active) return;
      const dx = e.clientX - dragRef.current.startPointerX;
      const dy = e.clientY - dragRef.current.startPointerY;
      if (Math.hypot(dx, dy) > 5) {
        dragRef.current.moved = true;
      }
      const next = clampPosition(dragRef.current.startPosX + dx, dragRef.current.startPosY + dy);
      setPosition(next);
    };

    const handlePointerUp = () => {
      if (!dragRef.current.active) return;
      const wasDrag = dragRef.current.moved;
      dragRef.current.active = false;
      setIsDragging(false);
      if (!wasDrag) {
        setIsOpen((prev) => !prev);
      }
    };

    window.addEventListener('pointermove', handlePointerMove);
    window.addEventListener('pointerup', handlePointerUp);
    window.addEventListener('pointercancel', handlePointerUp);
    return () => {
      window.removeEventListener('pointermove', handlePointerMove);
      window.removeEventListener('pointerup', handlePointerUp);
      window.removeEventListener('pointercancel', handlePointerUp);
    };
  }, []);

  const startDrag = (e, toggleOnClick = true) => {
    if (e.button !== undefined && e.button !== 0) return;
    e.preventDefault();
    dragRef.current = {
      active: true,
      startPointerX: e.clientX,
      startPointerY: e.clientY,
      startPosX: position.x,
      startPosY: position.y,
      moved: !toggleOnClick,
    };
    setIsDragging(true);
  };

  const sendMessage = async (promptText) => {
    const query = (promptText ?? input).trim();
    if (!query || sending) return;

    setMessages((prev) => [...prev, { role: 'user', text: query }]);
    setInput('');
    setSending(true);
    try {
      const { data } = await api.post('/ai/query', { prompt: query });
      setMessages((prev) => [
        ...prev,
        {
          role: 'assistant',
          text: data.summary,
          meta: `Engine: ${data.aiProviderUsed} · Cost: ${Number(data.epsilonConsumed).toFixed(2)} ε · Leak Filter Verified`,
        },
      ]);
      await refreshProfile();
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        {
          role: 'assistant',
          text: err.response?.data?.message || 'Query blocked or failed.',
          isError: true,
        },
      ]);
    } finally {
      setSending(false);
    }
  };

  const boxWidth = typeof window !== 'undefined' ? Math.min(395, window.innerWidth - 24) : 395;
  const boxHeight = typeof window !== 'undefined' ? Math.min(510, window.innerHeight - 110) : 510;
  const boxLeft =
    typeof window !== 'undefined'
      ? Math.min(
          Math.max(12, position.x + BUTTON_SIZE - boxWidth),
          window.innerWidth - boxWidth - 12
        )
      : position.x;
  const openAbove =
    typeof window !== 'undefined' ? position.y > boxHeight + 24 || position.y > window.innerHeight / 2 : true;
  const boxTop =
    typeof window !== 'undefined'
      ? openAbove
        ? Math.max(12, position.y - boxHeight - 12)
        : Math.min(window.innerHeight - boxHeight - 12, position.y + BUTTON_SIZE + 12)
      : position.y;

  return (
    <>
      {/* Pop-up Chat Box */}
      {isOpen && (
        <div
          style={{ left: `${boxLeft}px`, top: `${boxTop}px`, width: `${boxWidth}px`, height: `${boxHeight}px` }}
          className="animate-pop-in fixed z-50 bg-white/95 dark:bg-slate-900/95 backdrop-blur-xl rounded-3xl border border-slate-200 dark:border-slate-700 shadow-2xl shadow-indigo-950/25 flex flex-col overflow-hidden"
          role="dialog"
          aria-label="AI Privacy Assistant Chat"
        >
          {/* Draggable Chat Header */}
          <div
            onPointerDown={(e) => startDrag(e, false)}
            className="px-4 py-3.5 bg-gradient-to-r from-[#1F3864] via-indigo-700 to-teal-600 text-white flex items-center justify-between cursor-grab active:cursor-grabbing select-none"
          >
            <div className="flex items-center gap-2.5">
              <div className="w-8 h-8 rounded-full bg-white/15 flex items-center justify-center">
                <Bot className="w-4 h-4 text-emerald-300" />
              </div>
              <div>
                <h2 className="text-sm font-bold leading-tight flex items-center gap-1.5">
                  AI Privacy Assistant
                  <GripHorizontal className="w-3.5 h-3.5 opacity-60" />
                </h2>
                <p className="text-[11px] text-cyan-100/90 flex items-center gap-1">
                  <ShieldCheck className="w-3 h-3 text-emerald-300" /> Output Leak Filter ON
                </p>
              </div>
            </div>
            <button
              type="button"
              onPointerDown={(e) => e.stopPropagation()}
              onClick={() => setIsOpen(false)}
              className="btn-fun p-1.5 rounded-xl hover:bg-white/20 text-slate-100 transition cursor-pointer"
              aria-label="Close chat"
            >
              <Minimize2 className="w-4 h-4" />
            </button>
          </div>

          {/* Quick Prompts */}
          <div className="px-3 py-2.5 bg-slate-50/90 dark:bg-slate-800/70 border-b border-slate-200 dark:border-slate-800 flex flex-wrap gap-1.5">
            {QUICK_PROMPTS.map((q) => (
              <button
                key={q}
                type="button"
                onClick={() => sendMessage(q)}
                disabled={sending}
                className="btn-fun text-[11px] font-medium px-2.5 py-1 rounded-full bg-white dark:bg-slate-800 border border-slate-200 dark:border-slate-700 hover:border-teal-400 hover:text-indigo-700 dark:hover:text-emerald-300 text-slate-700 dark:text-slate-200 cursor-pointer"
              >
                {q}
              </button>
            ))}
          </div>

          {/* Messages */}
          <div className="flex-1 overflow-y-auto p-4 space-y-3 bg-transparent">
            {messages.map((m, idx) => (
              <div key={idx} className={`flex gap-2 animate-fade-up ${m.role === 'user' ? 'justify-end' : 'justify-start'}`}>
                {m.role === 'assistant' && (
                  <div className="w-7 h-7 rounded-full bg-gradient-to-br from-[#1F3864] to-teal-500 text-white flex items-center justify-center shrink-0 mt-0.5 shadow-xs">
                    <Bot className="w-3.5 h-3.5 text-white" />
                  </div>
                )}
                <div
                  className={`max-w-[80%] rounded-2xl px-3.5 py-2.5 text-xs sm:text-sm leading-relaxed ${
                    m.role === 'user'
                      ? 'bg-gradient-to-r from-[#1F3864] to-indigo-600 text-white shadow-sm'
                      : m.isError
                      ? 'bg-red-50 dark:bg-red-950/60 border border-red-200 dark:border-red-800 text-red-700 dark:text-red-300'
                      : 'bg-slate-100 dark:bg-slate-800 text-slate-800 dark:text-slate-100'
                  }`}
                >
                  <p className="whitespace-pre-wrap">{m.text}</p>
                  {m.meta && <p className="text-[10px] opacity-75 mt-1">{m.meta}</p>}
                </div>
                {m.role === 'user' && (
                  <div className="w-7 h-7 rounded-full bg-gradient-to-br from-emerald-400 to-teal-600 text-white flex items-center justify-center shrink-0 mt-0.5 shadow-xs">
                    <UserIcon className="w-3.5 h-3.5" />
                  </div>
                )}
              </div>
            ))}
            {sending && (
              <div className="flex items-center gap-1.5 text-xs text-indigo-600 dark:text-emerald-400 font-medium pl-9">
                <span className="w-2 h-2 rounded-full bg-current animate-bounce" />
                <span className="w-2 h-2 rounded-full bg-current animate-bounce [animation-delay:0.15s]" />
                <span className="w-2 h-2 rounded-full bg-current animate-bounce [animation-delay:0.3s]" />
              </div>
            )}
            <div ref={messagesEndRef} />
          </div>

          {/* Input Bar */}
          <form
            onSubmit={(e) => {
              e.preventDefault();
              sendMessage();
            }}
            className="p-3 border-t border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950 flex gap-2"
          >
            <input
              type="text"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Ask about your data or budget..."
              className="flex-1 rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-xs sm:text-sm focus:border-indigo-500 dark:focus:border-teal-400 focus:ring-2 focus:ring-indigo-500/20 outline-none"
            />
            <button
              type="submit"
              disabled={sending || !input.trim()}
              className="btn-fun px-3.5 py-2 rounded-xl bg-gradient-to-r from-[#1F3864] to-teal-500 text-white text-xs sm:text-sm font-semibold inline-flex items-center gap-1.5 disabled:opacity-50 cursor-pointer"
              aria-label="Send message"
            >
              <Send className="w-3.5 h-3.5" />
            </button>
          </form>
        </div>
      )}

      {/* Draggable Floating Round Circle with Pulse Ring */}
      <div
        style={{
          left: `${position.x}px`,
          top: `${position.y}px`,
          width: `${BUTTON_SIZE}px`,
          height: `${BUTTON_SIZE}px`,
        }}
        className="fixed z-50"
      >
        {!isOpen && (
          <span className="pointer-events-none absolute inset-0 rounded-full bg-teal-400/50 animate-pulse-ring" />
        )}
        <button
          type="button"
          onPointerDown={(e) => startDrag(e, true)}
          style={{ touchAction: 'none' }}
          title="Drag anywhere or click to open AI Privacy Assistant"
          aria-label={isOpen ? 'Close AI Privacy Assistant' : 'Open AI Privacy Assistant'}
          className={`relative w-full h-full rounded-full bg-gradient-to-br from-[#1F3864] via-indigo-600 to-teal-500 animate-gradient-x text-white shadow-xl shadow-indigo-600/35 border-2 border-white/80 dark:border-emerald-300/70 flex items-center justify-center select-none transition-transform duration-200 ${
            isDragging ? 'scale-110 cursor-grabbing' : 'hover:scale-110 cursor-grab'
          }`}
        >
          {isOpen ? (
            <X className="w-6 h-6 text-white" />
          ) : (
            <div className="relative flex items-center justify-center">
              <Bot className="w-7 h-7 text-white" />
              <Sparkles className="w-3.5 h-3.5 text-amber-300 absolute -top-1.5 -right-2 animate-pulse" />
            </div>
          )}
        </button>
      </div>
    </>
  );
}
