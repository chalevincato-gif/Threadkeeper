import { decodeDomainIds } from './decodeDomainIds'
import { loadLanguage } from '@/system/i18n/Language'
import {loadSession,invalidateSession} from './authSession'
import {accountId,accountSignal} from './accountScope'
import {getWorkspaceMode,workspacePath} from './workspace'

interface ErrorResponse {
  message?: string
  code?: string
}

export class APIError extends Error {
  readonly code: string
  readonly status: number
  constructor(code: string, status = 0) {
    const zh = loadLanguage() === 'zh'
    const messages: Record<string, string> = zh ? {
      VALIDATION_ERROR:'请检查提交的内容。', NOT_FOUND:'该记录已不存在。', CONFLICT:'状态已变化，请刷新后重试；上次操作可能已成功。',
      NETWORK_ERROR:'连接中断，请刷新确认上次操作的结果后再重试。', TIMEOUT:'请求超时，操作可能已成功，请刷新确认。',
      MALFORMED_RESPONSE:'服务器返回了无法读取的响应。', INTERNAL_ERROR:'请求失败，请稍后重试。', DATABASE_ERROR:'数据库请求失败，请稍后重试。', UNAUTHORIZED:'请重新登录。', FORBIDDEN:'不允许执行此操作。',
    } : {
      VALIDATION_ERROR:'Please check the submitted values.', NOT_FOUND:'This record no longer exists.', CONFLICT:'State changed. Refresh before retrying; the previous request may have succeeded.',
      NETWORK_ERROR:'Connection lost. Refresh to confirm the previous action before retrying.', TIMEOUT:'Request timed out. It may have succeeded; refresh before retrying.',
      MALFORMED_RESPONSE:'The server returned an unreadable response.', INTERNAL_ERROR:'The request failed. Please retry later.', DATABASE_ERROR:'The database request failed. Please retry later.', UNAUTHORIZED:'Please sign in again.', FORBIDDEN:'This action is not permitted.',
    }
    super(code==='RATE_LIMITED'?(zh?'请求过于频繁，请稍后重试。':'Too many requests. Please retry later.'):code==='REAUTHENTICATION_REQUIRED'?(zh?'请重新验证登录后导出。':'Verify your sign-in again before exporting.'):(messages[code] ?? messages.INTERNAL_ERROR)); this.code=code; this.status=status
  }
}

export function openSampleWorkspace(): Promise<{ok: boolean}> {
  return request('/api/opensampleworkspaceapi', {}, 'demo', 35000)
}

export function apiRequest<Response>(path: string, body: unknown): Promise<Response> {
  return request(path, body, getWorkspaceMode(), 20000)
}

async function request<Response>(path: string, body: unknown, workspace: 'personal' | 'demo', timeout: number): Promise<Response> {
  if(!/^\/api\/[a-z0-9]+$/i.test(path))throw new APIError('FORBIDDEN',403)
  const expected=accountId()
  const session=await loadSession({reuseRecent:true})
  if(!session || expected!==null&&expected!==session.userId)throw new APIError('UNAUTHORIZED',401)
  const controller = new AbortController()
  const scope = accountSignal()
  const timer = window.setTimeout(() => controller.abort(),timeout)
  return fetch(workspacePath(path, workspace), {
    method: 'POST',
    credentials: 'same-origin',
    redirect: 'error',
    headers: {
      'Content-Type': 'application/json',
      'X-CSRF-Token':session.csrfToken,
    },
    body: JSON.stringify(body),
    signal: AbortSignal.any([controller.signal,scope]),
  }).catch(() => { throw new APIError(controller.signal.aborted ? 'TIMEOUT' : 'NETWORK_ERROR') }).then(async response => {

  if (!response.ok) {
    if(response.status===401){if(!scope.aborted)invalidateSession();throw new APIError('UNAUTHORIZED',401)}
    const errorBody = await readErrorBody(response,controller.signal)
    throw new APIError(errorBody.code ?? (response.status === 400 ? 'VALIDATION_ERROR' : response.status === 404 ? 'NOT_FOUND' : response.status === 409 ? 'CONFLICT' : 'INTERNAL_ERROR'),response.status)
  }

  if (response.status === 204) {
    return undefined as Response
  }

  const payload: unknown = await response.json().catch(() => { throw new APIError(controller.signal.aborted ? 'TIMEOUT' : 'MALFORMED_RESPONSE',response.status) })
  if(scope.aborted || accountId()!==session.userId)throw new APIError('UNAUTHORIZED',401)
  if(payload === null || typeof payload !== 'object') throw new APIError('MALFORMED_RESPONSE',response.status)
  return decodeDomainIds(payload) as Response
  }).finally(() => window.clearTimeout(timer))
}

async function readErrorBody(response: Response, signal: AbortSignal): Promise<ErrorResponse> {
  try {
    const value: unknown = await response.json()
    return value && typeof value === 'object' ? {
      code: 'code' in value && typeof value.code === 'string' ? value.code : undefined,
      message: 'message' in value && typeof value.message === 'string' ? value.message : undefined,
    } : {}
  } catch {
    if(signal.aborted) throw new APIError('TIMEOUT',response.status)
    return {}
  }
}
