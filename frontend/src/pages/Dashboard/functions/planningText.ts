const zh: Readonly<Record<string,string>> = {
 'Partial progress only: remaining estimate exceeds the default session duration': '剩余预计时间超过默认专注时长：本次只能完成一部分',
 'Another session will be required': '还需要另一次专注',
 'Another session will be required; consider a longer slot for uninterrupted work': '还需要另一次专注；如需连续工作，可选择更长的空闲时段',
 'Ordered by deadline urgency, risk, priority, then fit within the available slot': '依次根据截止紧迫程度、风险、优先级和时段适配排序',
 'Overdue commitment': '任务已逾期',
 'No estimate: a short starter session is suggested': '尚未估算：建议先进行一次短时专注',
 'Estimate already used: reassess scope; a short continuation is suggested': '已达到预计时间：建议重新评估范围并短时继续',
 'Partial progress only: remaining estimate exceeds this slot': '剩余预计时间超出当前时段：本次只能完成一部分',
 'Remaining estimate fits this slot': '剩余预计时间适合此时段',
 'A focus session is already running; continue or pause it first': '已有专注正在进行，请先继续或暂停该专注',
 'No actionable commitments: add a task or resolve waiting items and dependencies': '暂无可执行任务：请添加任务或解决等待事项和依赖',
 'Currently unavailable: recommendation is for the next free slot': '当前无空闲时间：建议适用于下一个空闲时段',
 'No available focus time in the current planning horizon': '当前规划范围内没有可用专注时间',
}
export function planningText(value: string, language: 'en' | 'zh'): string {
 return language === 'zh' ? zh[value] ?? value : value
}
