import { useEffect, useState } from 'react'
import api, { OAUTH_BASE_URL } from '../services/api'

const providerNames = {
  google: 'Google',
  github: 'GitHub',
}

export default function SocialAuthButtons() {
  const [providers, setProviders] = useState([])
  const [loadError, setLoadError] = useState(false)

  useEffect(() => {
    let active = true
    api.get('/auth/oauth/providers')
      .then(({ data }) => {
        if (active) setProviders(data)
      })
      .catch(() => {
        if (active) setLoadError(true)
      })
    return () => { active = false }
  }, [])

  if (loadError) {
    return <p className="social-auth-message" role="status">Social sign-in options are currently unavailable.</p>
  }
  if (providers.length === 0) return null

  return (
    <div className="social-auth">
      <p className="social-auth-divider"><span>Or continue with</span></p>
      <div className="social-auth-options">
        {providers.filter((provider) => providerNames[provider]).map((provider) => (
          <a
            className="social-auth-button"
            href={`${OAUTH_BASE_URL}/oauth2/authorization/${provider}`}
            key={provider}
          >
            Continue with {providerNames[provider]}
          </a>
        ))}
      </div>
    </div>
  )
}
