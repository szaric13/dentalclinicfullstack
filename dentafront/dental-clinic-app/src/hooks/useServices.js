import { publicApi } from "../lib/services.js"
import { useLoad } from "./useLoad.js"

/** What patients can book online. */
export function useServices() {
  return useLoad(publicApi.services)
}
