import { useSyncExternalStore } from "react";
import useAuth from "../../hooks/useAuth";

const changed = "resto-notification-sound";
function subscribe(listener) {
  window.addEventListener(changed, listener);
  window.addEventListener("storage", listener);
  return () => {
    window.removeEventListener(changed, listener);
    window.removeEventListener("storage", listener);
  };
}

export default function useNotificationSound() {
  const { user } = useAuth();
  const key = `resto.sound.${user.id}`;
  const enabled = useSyncExternalStore(subscribe, () => localStorage.getItem(key) !== "off");
  function toggle() {
    localStorage.setItem(key, enabled ? "off" : "on");
    window.dispatchEvent(new Event(changed));
  }
  return [enabled, toggle];
}
