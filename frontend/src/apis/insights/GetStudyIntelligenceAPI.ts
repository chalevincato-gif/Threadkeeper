import { APIMessage } from '@/system/api/APIMessage'
import type { StudyIntelligenceResponse } from '@/objects/insights/StudyIntelligenceResponse'
export class GetStudyIntelligenceAPI extends APIMessage<StudyIntelligenceResponse> {
 readonly zoneId:string;readonly historyDays:number;readonly workingStart:string;readonly workingEnd:string;readonly dailyStudyMinutes:number
 readonly studyDays=[1,2,3,4,5]
 constructor(zoneId:string,historyDays:number,workingStart:string,workingEnd:string,dailyStudyMinutes:number){super();this.zoneId=zoneId;this.historyDays=historyDays;this.workingStart=workingStart;this.workingEnd=workingEnd;this.dailyStudyMinutes=dailyStudyMinutes}
 send():Promise<StudyIntelligenceResponse>{return super.send()}
}
