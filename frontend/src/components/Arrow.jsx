import { ArrowLeft, ArrowRight, ArrowUpRight } from "lucide-react"

const ICONS = { right: ArrowRight, left: ArrowLeft, out: ArrowUpRight }

export default function Arrow({ to = "right" }) {
  const Icon = ICONS[to]
  return <Icon size={17} strokeWidth={1.75} aria-hidden="true" />
}
