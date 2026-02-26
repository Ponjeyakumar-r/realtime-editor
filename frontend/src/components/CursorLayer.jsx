export default function CursorLayer({ cursors, me }) {

  return (
    <div>
      <h3>Live Cursors</h3>
      {cursors
        .filter(c => c.username !== me)
        .map(c => (
          <div key={c.username}>
            🟢 {c.username} at {c.position}
          </div>
        ))
      }
    </div>
  );
}