import { useEffect, useRef, useState } from "react";
import SockJS from "sockjs-client";
import Stomp from "stompjs";

import EditorArea from "../components/EditorArea";
import PresencePanel from "../components/PresencePanel";
import CursorLayer from "../components/CursorLayer";

export default function EditorPage() {

  const [username, setUsername] = useState("");
  const [docId, setDocId] = useState(1);

  const [content, setContent] = useState("");
  const [version, setVersion] = useState(0);

  const [users, setUsers] = useState([]);
  const [cursors, setCursors] = useState([]);

  const stompClient = useRef(null);

  // ==============================
  // CONNECT SOCKET ON LOAD
  // ==============================
  useEffect(() => {

    const socket = new SockJS("http://localhost:8080/ws");
    const stomp = Stomp.over(socket);
    stomp.debug = null;

    stomp.connect({}, () => {
      console.log("Connected");
      stompClient.current = stomp;
    });

  }, []);

  // ==============================
  // JOIN DOCUMENT
  // ==============================
  const joinDocument = async () => {

    if (!stompClient.current) {
      alert("Socket not ready");
      return;
    }

    // Load snapshot
    const res = await fetch(`http://localhost:8080/documents/${docId}`);
    const doc = await res.json();

    setContent(doc.content || "");
    setVersion(doc.version || 0);

    // Document updates
    stompClient.current.subscribe(`/topic/document/${docId}`, msg => {

      const d = JSON.parse(msg.body);
      setContent(d.content || "");
      setVersion(d.version || 0);
    });

    // Presence
    stompClient.current.subscribe(`/topic/presence/${docId}`, msg => {

      const p = JSON.parse(msg.body);
      setUsers(p.users || []);
    });

    // Cursor
    stompClient.current.subscribe(`/topic/cursor/${docId}`, msg => {

      const c = JSON.parse(msg.body);
      setCursors(prev => [...prev.filter(x => x.username !== c.username), c]);
    });

    // Send join
    stompClient.current.send("/app/join", {}, JSON.stringify({
      documentId: Number(docId),
      users: [username]
    }));
  };

  // ==============================
  // SEND EDIT
  // ==============================
  const sendEdit = (msg) => {

    if (!stompClient.current) return;

    stompClient.current.send("/app/edit", {}, JSON.stringify({
      ...msg,
      username,
      documentId: Number(docId),
      version
    }));
  };

  // ==============================
  // SEND CURSOR
  // ==============================
  const sendCursor = (position) => {

    if (!stompClient.current) return;

    stompClient.current.send("/app/cursor", {}, JSON.stringify({
      documentId: Number(docId),
      username,
      position
    }));
  };

  return (
    <div style={{padding:"20px"}}>

      <h2>Realtime Editor (React)</h2>

      <input
        placeholder="Username"
        value={username}
        onChange={e => setUsername(e.target.value)}
      />

      <br/><br/>

      <input
        value={docId}
        onChange={e => setDocId(e.target.value)}
      />

      <button onClick={joinDocument}>Join Document</button>

      <PresencePanel users={users}/>
      <CursorLayer cursors={cursors} me={username}/>

    <EditorArea
  content={content}
  onEdit={sendEdit}
  onCursor={sendCursor}
  cursors={cursors}
  me={username}
   />

    </div>
  );
}