import { useEffect, useRef, useCallback } from "react";

// Cursor colors assigned per username
const CURSOR_COLORS = [
  "#FF6B6B", "#4ECDC4", "#FFE66D", "#A8E6CF",
  "#FF8B94", "#B8B5FF", "#FFA07A", "#98D8C8",
];

function stringToColor(str) {
  let hash = 0;
  for (let i = 0; i < str.length; i++) {
    hash = str.charCodeAt(i) + ((hash << 5) - hash);
  }
  return CURSOR_COLORS[Math.abs(hash) % CURSOR_COLORS.length];
}

export default function EditorArea({ content, onEdit, onCursor, cursors, me }) {
  const ref = useRef(null);
  const lastValue = useRef("");
  // Scrollable wrapper ref — cursor overlays are positioned relative to this
  const wrapperRef = useRef(null);

  // ==============================
  // SYNC CONTENT FROM SERVER
  // ==============================
  useEffect(() => {
    if (ref.current && ref.current.innerText !== content) {
      const selection = window.getSelection();
      let savedOffset = 0;

      if (selection && selection.rangeCount > 0) {
        try {
          const range = selection.getRangeAt(0);
          const preCaretRange = range.cloneRange();
          preCaretRange.selectNodeContents(ref.current);
          preCaretRange.setEnd(range.endContainer, range.endOffset);
          savedOffset = preCaretRange.toString().length;
        } catch (_) {}
      }

      ref.current.innerText = content || "";
      lastValue.current = content || "";

      // Restore caret using shared helper
      try {
        const pos = getNodeAndOffset(ref.current, savedOffset);
        if (pos && selection) {
          const newRange = document.createRange();
          newRange.setStart(pos.node, pos.offset);
          newRange.collapse(true);
          selection.removeAllRanges();
          selection.addRange(newRange);
        }
      } catch (_) {}
    }
  }, [content]);

  // ==============================
  // ACCURATE CARET COORDINATES
  //
  // Key fixes vs the old version:
  //  1. Uses the shared getNodeAndOffset() helper (same logic as caret restore)
  //     so the walk is consistent everywhere.
  //  2. Coordinates are relative to wrapperRef (the scrollable div), not the
  //     viewport — so they stay correct after the user scrolls.
  //  3. Adds wrapper.scrollLeft / scrollTop so the overlay element, which is
  //     absolute-positioned inside the wrapper, lands exactly on the character.
  //  4. Clamps pos to [0, textLen] to avoid out-of-range walks.
  // ==============================
  const getCaretCoordinates = useCallback((pos) => {
    const el = ref.current;
    const wrapper = wrapperRef.current;
    if (!el || !wrapper) return { left: 0, top: 0 };

    // Clamp to valid range
    const textLen = (el.innerText || "").length;
    const clampedPos = Math.max(0, Math.min(pos, textLen));

    const location = getNodeAndOffset(el, clampedPos);
    if (!location) return { left: 0, top: 0 };

    const range = document.createRange();
    range.setStart(location.node, location.offset);
    range.collapse(true);

    const rect = range.getBoundingClientRect();
    const wrapperRect = wrapper.getBoundingClientRect();

    return {
      left: rect.left - wrapperRect.left + wrapper.scrollLeft,
      top:  rect.top  - wrapperRect.top  + wrapper.scrollTop,
    };
  }, []);

  // ==============================
  // INPUT EDIT HANDLER
  // ==============================
  const handleInput = useCallback(() => {
    const newValue = ref.current.innerText;
    const oldValue = lastValue.current;

    let start = 0;
    while (
      start < oldValue.length &&
      start < newValue.length &&
      oldValue[start] === newValue[start]
    ) {
      start++;
    }

    let endOld = oldValue.length - 1;
    let endNew = newValue.length - 1;
    while (
      endOld >= start &&
      endNew >= start &&
      oldValue[endOld] === newValue[endNew]
    ) {
      endOld--;
      endNew--;
    }

    const deleteLength = endOld >= start ? endOld - start + 1 : 0;
    const insertedText =
      endNew >= start ? newValue.substring(start, endNew + 1) : null;

    onEdit?.({ position: start, insertedText, deleteLength });
    lastValue.current = newValue;
  }, [onEdit]);

  // ==============================
  // SEND CURSOR POSITION
  // ==============================
  const emitCursor = useCallback(() => {
    const selection = window.getSelection();
    if (!selection || !selection.rangeCount || !ref.current) return;

    try {
      const range = selection.getRangeAt(0);
      const preCaretRange = range.cloneRange();
      preCaretRange.selectNodeContents(ref.current);
      preCaretRange.setEnd(range.endContainer, range.endOffset);
      const cursorPos = preCaretRange.toString().length;
      onCursor?.(cursorPos);
    } catch (_) {}
  }, [onCursor]);

  const handleKeyUp   = useCallback(emitCursor, [emitCursor]);
  const handleMouseUp = useCallback(emitCursor, [emitCursor]);
  const handleClick   = useCallback(emitCursor, [emitCursor]);

  // ==============================
  // UI
  // ==============================
  return (
    <div
      style={{
        position: "relative",
        width: "100%",
        height: "100%",
        fontFamily: "'JetBrains Mono', 'Fira Code', 'Cascadia Code', monospace",
        fontSize: "15px",
        lineHeight: "1.7",
        background: "#0f1117",
        borderRadius: "12px",
        boxShadow: "0 0 0 1px rgba(255,255,255,0.06), 0 8px 32px rgba(0,0,0,0.5)",
        overflow: "hidden",
      }}
    >
      {/* Editor chrome bar */}
      <div
        style={{
          display: "flex",
          alignItems: "center",
          gap: "6px",
          padding: "10px 16px",
          background: "rgba(255,255,255,0.03)",
          borderBottom: "1px solid rgba(255,255,255,0.06)",
        }}
      >
        {["#FF5F57", "#FFBD2E", "#28CA42"].map((c, i) => (
          <div
            key={i}
            style={{ width: 12, height: 12, borderRadius: "50%", background: c, opacity: 0.85 }}
          />
        ))}
        <span
          style={{
            marginLeft: "auto",
            fontSize: "11px",
            color: "rgba(255,255,255,0.25)",
            letterSpacing: "0.08em",
            textTransform: "uppercase",
          }}
        >
          collaborative · {Array.isArray(cursors) ? new Set([...(cursors.map(c => c.username)), me]).size : 1} online
        </span>
      </div>

      {/*
        wrapperRef — position:relative so absolute cursor overlays are
        positioned relative to THIS element (not the outer card).
        overflow:auto exposes scrollLeft/scrollTop for offset correction.
      */}
      <div ref={wrapperRef} style={{ position: "relative", overflow: "auto" }}>
        {/* Line numbers */}
        <LineNumbers content={lastValue.current} />

        {/* Contenteditable */}
        <div
          ref={ref}
          contentEditable
          suppressContentEditableWarning
          spellCheck={false}
          onInput={handleInput}
          onKeyUp={handleKeyUp}
          onMouseUp={handleMouseUp}
          onClick={handleClick}
          style={{
            outline: "none",
            minHeight: "320px",
            padding: "16px 16px 16px 58px",
            color: "#e2e8f0",
            caretColor: "#7dd3fc",
            whiteSpace: "pre-wrap",
            wordBreak: "break-word",
            overflowWrap: "break-word",
            tabSize: 2,
          }}
        />

        {/* Remote cursors — inside the same wrapper so they scroll with content */}
        {Array.isArray(cursors) &&
          cursors
            .filter((c) => c.username !== me)
            .map((c) => {
              const pos = getCaretCoordinates(c.position || 0);
              const color = stringToColor(c.username);
              return (
                <RemoteCursor
                  key={c.username}
                  x={pos.left}
                  y={pos.top}
                  color={color}
                  username={c.username}
                />
              );
            })}
      </div>
    </div>
  );
}

// ==============================
// SHARED HELPER
// Walk the text-node tree of `root` and return { node, offset }
// corresponding to character index `pos`.
// Children are pushed in reverse so we visit left-to-right.
// ==============================
function getNodeAndOffset(root, pos) {
  let charIndex = 0;
  const stack = [root];

  while (stack.length) {
    const node = stack.pop();

    if (node.nodeType === Node.TEXT_NODE) {
      const next = charIndex + node.length;
      if (pos >= charIndex && pos <= next) {
        return { node, offset: pos - charIndex };
      }
      charIndex = next;
    } else {
      for (let i = node.childNodes.length - 1; i >= 0; i--) {
        stack.push(node.childNodes[i]);
      }
    }
  }
  return null;
}

// ==============================
// LINE NUMBERS COMPONENT
// ==============================
function LineNumbers({ content }) {
  const lines = (content || "").split("\n");
  const count = Math.max(lines.length, 1);

  return (
    <div
      aria-hidden="true"
      style={{
        position: "absolute",
        top: 0,
        left: 0,
        width: "42px",
        padding: "16px 0",
        textAlign: "right",
        paddingRight: "10px",
        userSelect: "none",
        pointerEvents: "none",
        color: "rgba(255,255,255,0.18)",
        fontSize: "13px",
        lineHeight: "1.7",
        fontFamily: "inherit",
        borderRight: "1px solid rgba(255,255,255,0.05)",
        boxSizing: "border-box",
      }}
    >
      {Array.from({ length: count }, (_, i) => (
        <div key={i}>{i + 1}</div>
      ))}
    </div>
  );
}

// ==============================
// REMOTE CURSOR COMPONENT
// ==============================
function RemoteCursor({ x, y, color, username }) {
  return (
    <div
      style={{
        position: "absolute",
        left: x,
        top: y,
        pointerEvents: "none",
        zIndex: 10,
        transform: "translateY(-1px)",
      }}
    >
      {/* Caret line */}
      <div
        style={{
          width: "2px",
          height: "1.2em",
          background: color,
          borderRadius: "2px",
          boxShadow: `0 0 6px ${color}88`,
          animation: "caretBlink 1.1s ease-in-out infinite",
        }}
      />

      {/* Label */}
      <div
        style={{
          position: "absolute",
          top: "-20px",
          left: "2px",
          background: color,
          color: "#000",
          fontSize: "10px",
          fontWeight: "700",
          padding: "1px 6px",
          borderRadius: "4px",
          whiteSpace: "nowrap",
          letterSpacing: "0.04em",
          boxShadow: `0 2px 8px ${color}66`,
          fontFamily: "'JetBrains Mono', 'Fira Code', monospace",
        }}
      >
        {username}
      </div>

      <style>{`
        @keyframes caretBlink {
          0%, 100% { opacity: 1; }
          50% { opacity: 0; }
        }
      `}</style>
    </div>
  );
}