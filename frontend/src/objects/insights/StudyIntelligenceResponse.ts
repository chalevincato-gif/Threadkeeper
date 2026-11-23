import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { AcademicCourseId } from '@/objects/academics/AcademicCourseId'
import type { SemesterJourneyResponse } from '@/objects/academics/SemesterJourneyResponse'
export type StudyPeriodName='night'|'morning'|'afternoon'|'evening'
export type StudyRecommendationKind='category_adjustment'|'session_consistency'|'recorded_period'|'weekly_overload'|'unrecorded_free_time'|'repeated_postponement'|'start_earlier'|'blocked_work'|'habit_change'
export type StudyRecommendation={kind:StudyRecommendationKind;subject:string|null;commitmentId:CommitmentId|null;sampleSize:number;value:number;comparison:number|null}
export type EstimateComparison={commitmentId:CommitmentId;title:string;category:string;courseId:AcademicCourseId|null;courseName:string|null;estimatedMinutes:number|null;actualMinutes:number;ratio:number|null;frozenEstimate:boolean;recompleted:boolean;completedAt:string}
export type StudyIntelligenceResponse={methodVersion:string;zoneId:string;startDate:string;endDate:string;historyDays:number;activeDays:number;totalMinutes:number;sessionCount:number;completedSessionCount:number;medianSessionMinutes:number|null;dailyBaselineMinutes:number|null;capacityReady:boolean;averageEstimateErrorPercent:number|null;estimateSamples:number;frozenSamples:number;activeSessionCount:number;
 days:{date:string;minutes:number;availableMinutes:number}[];
 weeks:{startDate:string;minutes:number;activeDays:number;completedTasks:number;availableMinutes:number;observedDays:number}[];
 periods:{period:StudyPeriodName;minutes:number;sessions:number;completedSessions:number;distinctDays:number}[];
 durations:{band:'short'|'quarter'|'half'|'long';sessions:number}[];
 estimates:EstimateComparison[];
 categories:{category:string;courseId:AcademicCourseId|null;sampleSize:number;trustedSamples:number;medianMinutes:number;minimumMinutes:number;maximumMinutes:number;medianRatio:number|null;suggestedMinutes:number|null}[];
 obstacles:{commitmentId:CommitmentId;title:string;postponements:number;firstFocusDate:string|null;deadline:string|null;lateStart:boolean;blocked:boolean;overEstimate:boolean;blockers:string[]}[];
 recommendations:StudyRecommendation[];forecast:SemesterJourneyResponse['forecast'];budgetUsed:number;evidenceSince:string|null}
