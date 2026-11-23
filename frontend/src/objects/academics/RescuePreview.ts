import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { AcademicCourseRecord } from './AcademicCourseRecord'
import type { AcademicMilestoneRecord } from './AcademicMilestoneRecord'
import type { SemesterJourneyResponse, AcademicAllocation } from './SemesterJourneyResponse'
export type RecoveryStrategy = 'deadline_first'|'dependency_first'|'balanced'
export type RescueScenario = { firstDate:string; days:number; zoneId:string; workingStart:string; workingEnd:string; dailyStudyMinutes:number; studyDays:number[];
 dayChanges:{date:string;lost:boolean;reducedMinutes:number;unexpectedMinutes:number}[];
 taskChanges:{commitmentId:CommitmentId;availableFrom:string|null;extraMinutes:number}[] }
export type RescueBlock = {commitmentId:CommitmentId;title:string;interval:{start:string;end:string}}
export type RescuePreview = { snapshot:string;generatedAt:string;commitments:CommitmentRecord[];courses:AcademicCourseRecord[];milestones:AcademicMilestoneRecord[];
 dependencies:{commitmentId:CommitmentId;blockingCommitmentId:CommitmentId}[];original:SemesterJourneyResponse['forecast'];
 strategies:{strategy:RecoveryStrategy;forecast:SemesterJourneyResponse['forecast']}[];freeSlots:{interval:{start:string;end:string}}[] }
export type RescuePlanInput = {scenario:RescueScenario;snapshot:string;strategy:RecoveryStrategy;allocations:AcademicAllocation[];generatedAt:string}
export type RescueApplication = RescuePlanInput & {requestId:string;blocks:RescueBlock[]}
