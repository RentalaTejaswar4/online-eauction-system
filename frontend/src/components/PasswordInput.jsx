import { useState } from 'react'

export default function PasswordInput({ id, label, ...inputProps }) {
  const [visible, setVisible] = useState(false)

  return (
    <label htmlFor={id}>
      {label}
      <span className="password-input-wrap">
        <input id={id} type={visible ? 'text' : 'password'} {...inputProps} />
        <button
          className="password-toggle"
          type="button"
          aria-label={visible ? 'Hide password' : 'Show password'}
          aria-pressed={visible}
          onClick={() => setVisible((current) => !current)}
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            {visible
              ? <><path d="M3 3l18 18" /><path d="M10.6 10.6a2 2 0 0 0 2.8 2.8" /><path d="M9.9 5.2A10.8 10.8 0 0 1 12 5c5.2 0 8.5 5.1 9 6-.3.6-1.3 2.2-3 3.5M6.2 6.2C4.3 7.4 3.3 9 3 11c.5.9 3.8 6 9 6 1 0 1.9-.2 2.7-.5" /></>
              : <><path d="M3 12s3.3-6 9-6 9 6 9 6-3.3 6-9 6-9-6-9-6Z" /><circle cx="12" cy="12" r="2.5" /></>}
          </svg>
        </button>
      </span>
    </label>
  )
}
