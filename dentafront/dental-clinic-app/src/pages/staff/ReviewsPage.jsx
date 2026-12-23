import { useLoad } from "../../hooks/useLoad.js"
import { formatDate } from "../../lib/dates.js"
import { formatRating } from "../../lib/format.js"
import { plural } from "../../lib/plural.js"
import { publicApi } from "../../lib/services.js"
import { LoadError, Loading } from "../../components/Notice.jsx"
import Stars from "../../components/Stars.jsx"
import { Empty, Panel, PanelHead } from "./Panel.jsx"
import { useStaffData } from "./StaffData.jsx"
import styles from "./ReviewsPage.module.css"

export default function ReviewsPage() {
  const { profile } = useStaffData()
  const { data: reviews, error, reload } = useLoad(() => publicApi.reviews(profile.id), [profile.id])
  const average = reviews?.length ? reviews.reduce((sum, review) => sum + review.rating, 0) / reviews.length : 0
  return (
    <>
      <PanelHead title="Ocene" text="Pacijenti ocenjuju posle završenog termina. Na sajtu se vide bez imena." />
      {error && <LoadError message="Ocene trenutno ne mogu da se učitaju." onRetry={reload} />}
      {!reviews && !error && <Loading />}
      {reviews && (
        <Panel>
          {reviews.length === 0 ? (
            <Empty>Još nema ocena.</Empty>
          ) : (
            <>
              <p className={styles.average}>
                <strong className="numbers">{formatRating(average)}</strong>
                <Stars value={average} size={22} />
                <span>{plural(reviews.length, "ocena", "ocene", "ocena")}</span>
              </p>
              <ul className={styles.list}>
                {reviews.map((review) => (
                  <li key={review.id}>
                    <p><Stars value={review.rating} size={16} /> <span>{formatDate(review.createdAt)}</span></p>
                    {review.comment && <p>{review.comment}</p>}
                  </li>
                ))}
              </ul>
            </>
          )}
        </Panel>
      )}
    </>
  )
}
