export type Memory={id:string;kind:'photo'|'note';caption:string;body:string;blob?:Blob;rank:number;createdAt:string}
export function validatePhoto(type:string,size:number):boolean{return ['image/jpeg','image/png','image/webp'].includes(type)&&size>0&&size<=8*1024*1024}
export function orderedMemories(items:readonly Memory[]):Memory[]{return items.toSorted((a,b)=>a.rank-b.rank||a.id.localeCompare(b.id))}

export function photoSignature(type:string,bytes:readonly number[]):boolean{
 return type==='image/jpeg'?bytes[0]===255&&bytes[1]===216&&bytes[2]===255:type==='image/png'?[137,80,78,71,13,10,26,10].every((v,i)=>bytes[i]===v):type==='image/webp'?[82,73,70,70].every((v,i)=>bytes[i]===v)&&[87,69,66,80].every((v,i)=>bytes[i+8]===v):false
}
