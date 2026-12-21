/**
 * KVKK information notice (aydınlatma metni), shown where personal data is collected.
 * Law 6698, article 10 lists what the person must be told; the legal reason is article 5(2)(c):
 * the data is needed to provide the account, so no consent is asked (desk research D-11, A-20).
 *
 * `forOther`: the data belongs to someone else (a buyer adding a reviewer), who must be told too.
 */
export default function PrivacyNotice({ forOther = false }: { forOther?: boolean }) {
  return (
    <details className="privacy-notice">
      <summary>
        {forOther
          ? 'Personal data notice (KVKK): please pass this on to the reviewer'
          : 'Personal data notice (KVKK)'}
      </summary>
      <ul>
        <li>
          <strong>Data controller:</strong> the operator of LocalReady (in this course project: the LocalReady
          project team, YZM303).
        </li>
        <li>
          <strong>What we store:</strong> full name, e-mail address and a one-way hash of the password. The
          password itself is never stored.
        </li>
        <li>
          <strong>Why:</strong> to log in, to send notifications, and to carry out supplier assessments.
        </li>
        <li>
          <strong>Who can see it:</strong> the users of the same company and the platform admin. It is not
          shared with any third party.
        </li>
        <li>
          <strong>How and on what legal basis:</strong> entered in this form, electronically. The data is needed
          to set up and provide the account (Law 6698, article 5(2)(c)), so no separate consent is asked.
        </li>
        <li>
          <strong>Your rights:</strong> under article 11 you may ask whether your data is processed, ask for it to
          be corrected or deleted, and object to its use. Write to the platform admin.
        </li>
      </ul>
    </details>
  )
}
