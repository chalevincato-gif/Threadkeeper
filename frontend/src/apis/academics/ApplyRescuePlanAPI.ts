import { APIMessage } from '@/system/api/APIMessage'
import type { RescueApplication } from '@/objects/academics/RescuePreview'
export class ApplyRescuePlanAPI extends APIMessage<{ok:boolean}> {
 readonly requestId;readonly scenario;readonly snapshot;readonly strategy;readonly allocations;readonly generatedAt;readonly blocks
 constructor(input:RescueApplication) {super();this.requestId=input.requestId;this.scenario=input.scenario;this.snapshot=input.snapshot;this.strategy=input.strategy;this.allocations=input.allocations;this.generatedAt=input.generatedAt;this.blocks=input.blocks}
}
