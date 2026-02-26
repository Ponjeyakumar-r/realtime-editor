export default function PresencePanel({ users }) {

  return (
    <div>
      <h3>Active Users</h3>
      {users.map(u => <div key={u}>👤 {u}</div>)}
    </div>
  );
}