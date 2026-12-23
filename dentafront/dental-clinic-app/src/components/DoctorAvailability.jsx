import { useCallback, useEffect, useState } from "react"
import { Trash2 } from "lucide-react"
import toast from "react-hot-toast"
import { Button, Card } from "./ui"
import { doctorApi } from "../lib/services"
import { apiError, formatDateTime } from "../lib/utils"

const DAYS = ["Ponedeljak", "Utorak", "Sreda", "Četvrtak", "Petak", "Subota"]
const FIELDS = [
    ["startTime", "Od"],
    ["endTime", "Do"],
    ["breakStart", "Pauza od"],
    ["breakEnd", "Pauza do"],
]
const EMPTY_DAY = { startTime: "", endTime: "", breakStart: "", breakEnd: "" }
const INPUT = "h-10 rounded-xl border border-input bg-card px-2 text-sm"

export default function DoctorAvailability() {
    const [hours, setHours] = useState({})
    const [timeOff, setTimeOff] = useState([])
    const [absence, setAbsence] = useState({ start: "", end: "", reason: "" })

    const load = useCallback(async () => {
        try {
            const [days, absences] = await Promise.all([doctorApi.workingHours(), doctorApi.timeOff()])
            setHours(Object.fromEntries(days.map(d => [d.dayOfWeek, {
                startTime: d.startTime.slice(0, 5),
                endTime: d.endTime.slice(0, 5),
                breakStart: d.breakStart?.slice(0, 5) ?? "",
                breakEnd: d.breakEnd?.slice(0, 5) ?? "",
            }])))
            setTimeOff(absences)
        } catch (err) {
            toast.error(apiError(err))
        }
    }, [])

    useEffect(() => { load() }, [load])

    const run = async (action, message) => {
        try {
            await action()
            toast.success(message)
            await load()
            return true
        } catch (err) {
            toast.error(apiError(err))
            return false
        }
    }

    const saveDay = (day) => {
        const values = hours[day] || EMPTY_DAY
        return run(() => doctorApi.saveWorkingHours({
            dayOfWeek: day,
            ...Object.fromEntries(FIELDS.map(([field]) => [field, values[field] || null])),
        }), "Radno vreme sačuvano")
    }

    const addAbsence = async (e) => {
        e.preventDefault()
        if (await run(() => doctorApi.addTimeOff({ ...absence, reason: absence.reason || null }), "Odsustvo dodato")) {
            setAbsence({ start: "", end: "", reason: "" })
        }
    }

    return (
        <Card className="mb-6">
            <h3 className="font-heading text-lg font-semibold mb-3">Radno vreme</h3>
            <p className="text-xs text-muted-foreground mb-4">Pon–Pet 08–19h, Sub 08–12h, Ned zatvoreno.</p>
            <div className="space-y-3">
                {DAYS.map((name, i) => {
                    const day = i + 1
                    const values = hours[day] || EMPTY_DAY
                    return (
                        <div key={day} className="flex flex-wrap gap-2 items-end p-3 rounded-xl border border-border bg-background">
                            <span className="w-24 pb-2 text-sm font-semibold">{name}</span>
                            {FIELDS.map(([field, label]) => (
                                <label key={field} className="text-xs text-muted-foreground">
                                    {label}
                                    <input type="time" className={`${INPUT} block w-32`} value={values[field]}
                                           onChange={e => setHours({ ...hours, [day]: { ...values, [field]: e.target.value } })} />
                                </label>
                            ))}
                            <Button size="sm" onClick={() => saveDay(day)}>Sačuvaj</Button>
                            {hours[day] && (
                                <Button size="sm" variant="outline"
                                        onClick={() => run(() => doctorApi.removeWorkingHours(day), `${name}: ne radite`)}>
                                    Ne radim
                                </Button>
                            )}
                        </div>
                    )
                })}
            </div>

            <h3 className="font-heading text-lg font-semibold mt-6 mb-3">Odsustva</h3>
            {timeOff.map(t => (
                <div key={t.id} className="mb-2 flex items-center justify-between rounded-xl border border-border bg-background p-3 text-sm">
                    <span>{formatDateTime(t.start)} – {formatDateTime(t.end)}{t.reason && ` · ${t.reason}`}</span>
                    <Button size="sm" variant="outline" aria-label="Ukloni odsustvo"
                            onClick={() => run(() => doctorApi.removeTimeOff(t.id), "Odsustvo uklonjeno")}>
                        <Trash2 size={14} />
                    </Button>
                </div>
            ))}
            <form onSubmit={addAbsence} className="flex flex-wrap gap-2 items-end">
                {[["start", "Od"], ["end", "Do"]].map(([field, label]) => (
                    <label key={field} className="text-xs text-muted-foreground">
                        {label}
                        <input type="datetime-local" required className={`${INPUT} block`} value={absence[field]}
                               onChange={e => setAbsence({ ...absence, [field]: e.target.value })} />
                    </label>
                ))}
                <label className="text-xs text-muted-foreground">
                    Razlog
                    <input maxLength={255} className={`${INPUT} block`} value={absence.reason}
                           onChange={e => setAbsence({ ...absence, reason: e.target.value })} />
                </label>
                <Button type="submit" size="sm">Dodaj odsustvo</Button>
            </form>
        </Card>
    )
}
