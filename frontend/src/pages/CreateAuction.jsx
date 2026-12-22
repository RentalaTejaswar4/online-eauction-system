import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { auctionService } from '../services/auctionService'
import { categoryService } from '../services/categoryService'
import { errorMessage } from '../utils/errorMessage'
import './AccountPages.css'
import './CreateAuction.css'

export default function CreateAuction() {
  const navigate = useNavigate()
  const [categories, setCategories] = useState([])
  const [form, setForm] = useState({ title: '', description: '', startingPrice: '', minimumBidIncrement: '', startTime: '', endTime: '', categoryId: '' })
  const [imageFile, setImageFile] = useState(null)
  const [documentFile, setDocumentFile] = useState(null)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)
  useEffect(() => { categoryService.list().then(({ data }) => setCategories(data)).catch(() => setError('Categories could not be loaded.')) }, [])
  function update(field, value) { setForm((current) => ({ ...current, [field]: value })) }
  async function submit(event) {
    event.preventDefault()
    setError('')
    setSaving(true)
    try {
      const payload = {
        ...form,
        startingPrice: Number(form.startingPrice),
        minimumBidIncrement: Number(form.minimumBidIncrement),
        categoryId: Number(form.categoryId),
        startTime: new Date(form.startTime).toISOString(),
        endTime: new Date(form.endTime).toISOString(),
      }
      const multipart = new FormData()
      multipart.append('auction', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
      if (imageFile) multipart.append('image', imageFile)
      if (documentFile) multipart.append('document', documentFile)
      const { data } = await auctionService.create(multipart)
      navigate(`/auctions/${data.id}`)
    } catch (requestError) {
      setError(errorMessage(requestError, 'Auction could not be created.'))
    } finally {
      setSaving(false)
    }
  }

  return <main className="account-page create-page"><p className="eyebrow">SELLER / NEW LOT</p><h1>Put it on the <em>floor.</em></h1><form className="account-form create-form" onSubmit={submit}><label>Title<input required maxLength="160" value={form.title} onChange={(event) => update('title', event.target.value)} /></label><label>Description<textarea required maxLength="10000" value={form.description} onChange={(event) => update('description', event.target.value)} /></label><div className="form-row"><label>Starting price<input required min="0.01" step="0.01" type="number" value={form.startingPrice} onChange={(event) => update('startingPrice', event.target.value)} /></label><label>Bid increment<input required min="0.01" step="0.01" type="number" value={form.minimumBidIncrement} onChange={(event) => update('minimumBidIncrement', event.target.value)} /></label></div><div className="form-row"><label>Starts<input required type="datetime-local" value={form.startTime} onChange={(event) => update('startTime', event.target.value)} /></label><label>Ends<input required type="datetime-local" value={form.endTime} onChange={(event) => update('endTime', event.target.value)} /></label></div><label>Category<select required value={form.categoryId} onChange={(event) => update('categoryId', event.target.value)}><option value="">Choose a category</option>{categories.map((category) => <option value={category.id} key={category.id}>{category.name}</option>)}</select></label><label>Auction image <span className="field-note">Optional · JPG, PNG, GIF · 10 MB max</span><input type="file" accept=".jpg,.jpeg,.png,.gif,image/jpeg,image/png,image/gif" onChange={(event) => setImageFile(event.target.files?.[0] || null)} />{imageFile && <span className="selected-upload">{imageFile.name}</span>}</label><label>Auction document <span className="field-note">Optional · PDF, DOC, DOCX · 10 MB max</span><input type="file" accept=".pdf,.doc,.docx,application/pdf,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document" onChange={(event) => setDocumentFile(event.target.files?.[0] || null)} />{documentFile && <span className="selected-upload">{documentFile.name}</span>}</label>{error && <p className="error-message">{error}</p>}<button className="button button-dark" disabled={saving} type="submit">{saving ? 'Publishing...' : 'Publish auction'} <span>→</span></button></form></main>
}
