import { APIMessage } from '@/system/api/APIMessage'
import type { RescuePlanInput,RescueBlock } from '@/objects/academics/RescuePreview'
export class PrepareRescuePlanAPI extends APIMessage<RescueBlock[]> {
 readonly scenario;readonly snapshot;readonly strategy;readonly allocations;readonly generatedAt
 constructor(input:RescuePlanInput) {super();this.scenario=input.scenario;this.snapshot=input.snapshot;this.strategy=input.strategy;this.allocations=input.allocations;this.generatedAt=input.generatedAt}
}
