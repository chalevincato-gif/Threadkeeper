import {useEffect,useState} from 'react'
export function useBlobURL(blob?:Blob){
 const [url,setURL]=useState<string>()
 useEffect(()=>{if(!blob)return;const value=URL.createObjectURL(blob);setURL(value);return()=>URL.revokeObjectURL(value)},[blob])
 return blob?url:undefined
}
