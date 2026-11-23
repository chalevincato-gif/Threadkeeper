import { APIMessage } from '@/system/api/APIMessage'
import type { RescueScenario,RescuePreview } from '@/objects/academics/RescuePreview'
export class SimulateRescueAPI extends APIMessage<RescuePreview> {
 readonly scenario:RescueScenario
 constructor(scenario:RescueScenario) { super();this.scenario=scenario }
}
