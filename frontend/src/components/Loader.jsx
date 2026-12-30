export default function Loader({ text = "Loading..." }) {
  return (
    <div className="message-state" data-testid="loader">
      <div className="loader" />
      <p>{text}</p>
    </div>
  );
}
