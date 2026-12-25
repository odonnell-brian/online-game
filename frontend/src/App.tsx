import { IdeaView } from "./component/IdeaView";
import { LocalGame } from "./component/LocalGame";

export default function App() {
  return (
    <main>
      <h1>Brian's Application</h1>
      <LocalGame />
      <IdeaView />
    </main>
  );
}
