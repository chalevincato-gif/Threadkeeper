import { sendAPI } from './sendAPI'

export abstract class APIMessage<Response> {
  declare readonly responseType: Response

  send(): Promise<Response> {
    return sendAPI<Response>(this)
  }
}
