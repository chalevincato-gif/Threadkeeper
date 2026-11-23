import { APIMessage } from '@/system/api/APIMessage'
import type { FocusSession } from '@/objects/focus/FocusSession'

export class CompleteFocusSessionAPI extends APIMessage<FocusSession> {
 readonly id: string
 constructor(id: string) { super(); this.id = id }
}
