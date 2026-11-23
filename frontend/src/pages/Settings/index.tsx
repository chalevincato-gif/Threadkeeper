import { PlanningSettings } from './components/PlanningSettings'
import { DataExport } from './components/DataExport'
import { useSearchParams } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { PageHeader, SectionTitle } from '@/components/ui/PageHeader'
import { GuideSteps, ConceptCards } from '@/pages/Settings/components/GuideContent'
import { useI18n } from '@/system/i18n/useI18n'
import { supportedLanguages } from '@/system/i18n/Language'
import { useTheme } from '@/system/preferences/useTheme'
import { themes } from '@/system/preferences/Theme'

type Tab = 'guide' | 'preferences'

export default function Settings() {
  const { t, language, setLanguage } = useI18n()
  const { theme, setTheme } = useTheme()
  const [searchParams, setSearchParams] = useSearchParams()

  const tab: Tab = searchParams.get('tab') === 'preferences' ? 'preferences' : 'guide'

  const selectTab = (next: Tab) => {
    setSearchParams(next === 'preferences' ? { tab: 'preferences' } : {})
  }


  return (
    <div className="space-y-6">
      <PageHeader title={t('settings.title')} subtitle={t('settings.subtitle')} />


      <div className="inline-flex rounded-xl border border-line bg-surface p-1">
        {(['guide', 'preferences'] as Tab[]).map((item) => (
          <button
            key={item}
            onClick={() => selectTab(item)}
            className={`rounded-lg px-3.5 py-1.5 text-sm font-medium transition-colors ${
              tab === item ? 'bg-clay-soft text-clay' : 'text-soft hover:text-ink'
            }`}
          >
            {t(item === 'guide' ? 'settings.tab.guide' : 'settings.tab.preferences')}
          </button>
        ))}
      </div>

      {tab === 'guide' ? (
        <div className="space-y-6">
          <Card>
<h2 className="mb-6 text-xl font-semibold">{language==='zh'?"几分钟就能开始":"Feel at home in a few minutes"}</h2>
            <GuideSteps />
          </Card>

          <Card tone="clay">
            <ConceptCards />
          </Card>
        </div>
      ) : (
        <div className="space-y-5">
          <PlanningSettings />
          <details><summary className="text-sm text-soft">{language==='zh'?"备份与导出":"Backup & export"}</summary><div className="mt-3"><DataExport/></div></details>
          <Card>
            <SectionTitle hint={t('settings.language.hint')}>{t('settings.language.title')}</SectionTitle>
            <div className="flex flex-wrap gap-2">
              {supportedLanguages.map((code) => (
                <Button
                  key={code}
                  variant={language === code ? 'primary' : 'secondary'}
                  aria-pressed={language===code}
                  onClick={() => setLanguage(code)}
                >
                  {t(code === 'en' ? 'lang.en' : 'lang.zh')}
                </Button>
              ))}
            </div>
          </Card>

          <Card>
            <SectionTitle hint={t('settings.theme.hint')}>{t('settings.theme.title')}</SectionTitle>
            <p className="mb-4 text-sm text-soft">{t('identity.appearance')}</p>
            <div className="flex flex-wrap gap-2">
              {themes.map((item) => (
                <Button key={item} aria-pressed={theme===item} variant={theme === item ? 'primary' : 'secondary'} onClick={() => setTheme(item)}>
                  <span className="block text-left"><span className="block">{t(`theme.${item}`)}</span><span className="mt-1 block max-w-60 text-xs font-normal">{t(`theme.${item}.description`)}</span></span>
                </Button>
              ))}
            </div>
          </Card>

          <Card tone="info">
            <SectionTitle hint={t('settings.about.version')}>{t('settings.about.title')}</SectionTitle>
            <p className="text-sm leading-relaxed text-soft">{t('settings.about.body')}</p>
          </Card>
        </div>
      )}
    </div>
  )
}
