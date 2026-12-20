"use client";

import { useSyncExternalStore } from "react";

const subscribe = () => () => {};
const clientReady = () => true;
const serverReady = () => false;

// Keep server-rendered controls disabled until React can handle the first click.
export function useClientReady() {
  return useSyncExternalStore(subscribe, clientReady, serverReady);
}
