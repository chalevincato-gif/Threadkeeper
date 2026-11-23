import { apiNameOf } from '@/system/api/apiNameOf'
import { apiRequest } from '@/system/api/apiRequest'
import type { APIMessage } from '@/system/api/APIMessage'
import { dataEvents } from './dataEvents'

export async function sendAPI<Response>(message: APIMessage<Response>) {
  const name=apiNameOf(message)
  const response=await apiRequest<Response>(`/api/${name}`, message)
  dataEvents(name).forEach(event=>window.dispatchEvent(new Event(event)))
  return response
}
