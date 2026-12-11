export const PLATFORMS = [['INSTAGRAM', 'Instagram'], ['FACEBOOK', 'Facebook'], ['GOOGLE_ADS', 'Google Ads'], ['YOUTUBE', 'YouTube']]
export const STATUSES = ['DRAFT', 'ACTIVE', 'PAUSED', 'COMPLETED']
export const OBJECTIVES = ['Awareness', 'Traffic', 'Conversions', 'Engagement', 'Leads']
export const AGE_GROUPS = ['18-24', '25-34', '35-44', '45-54', '55+']
export const TONES = ['professional', 'friendly', 'persuasive', 'playful', 'urgent']
export const platformLabel = (v) => (PLATFORMS.find((p) => p[0] === v) || [v, v])[1]
export const n = (v) => Number(v || 0).toLocaleString('en-IN')
export const money = (v) => '₹' + Number(v || 0).toLocaleString('en-IN', { maximumFractionDigits: 2 })
export const today = () => new Date().toISOString().slice(0, 10)
