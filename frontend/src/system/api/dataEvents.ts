/** Existing DOM notifications, emitted once after an acknowledged domain mutation. Reads never notify. */
export function dataEvents(apiName:string):readonly string[] {
 const task=['createcommitmentapi','updatecommitmentapi','completecommitmentapi','reopencommitmentapi','deletecommitmentapi','changecommitmentstatusapi','saveplanbapi','adddependencyapi','removedependencyapi','createwaitingitemapi','updatewaitingitemapi','markwaitingreceivedapi','recordfollowupapi','createfrictionapi','resolvefrictionapi']
 const schedule=['createscheduleeventapi','updatescheduleeventapi','deletescheduleeventapi','setscheduleexceptionapi','deletescheduleexceptionapi']
 const academics=['savesemesterapi','archivesemesterapi','saveacademiccourseapi','archiveacademiccourseapi','createacademicmilestoneapi','editacademicmilestoneapi','unlinkacademicmilestoneapi']
 const rewards=['createtaskrewardapi','edittaskrewardapi','archivetaskrewardapi','claimtaskrewardapi','reconciletaskrewardsapi']
 return task.includes(apiName)?['threadkeeper-tasks']:schedule.includes(apiName)?['threadkeeper-schedule']:academics.includes(apiName)?['threadkeeper-academics']:rewards.includes(apiName)?['threadkeeper-rewards']:
  ['startfocussessionapi','pausefocussessionapi','resumefocussessionapi','completefocussessionapi'].includes(apiName)?['threadkeeper-focus']:
  apiName==='applyrescueplanapi'?['threadkeeper-tasks','threadkeeper-schedule']:[]
}
