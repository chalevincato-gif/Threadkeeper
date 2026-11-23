package services.schedule

import cats.effect.{IO, IOApp}
import cats.syntax.all.*
import io.circe.{Decoder, Encoder, Json}
import services.schedule.objects.*
import services.schedule.utils.ScheduleEngine as E
import java.time.{DayOfWeek, Duration, Instant, LocalDate, LocalTime, ZoneId}
import java.util.UUID

/** Pure fixtures; no database classes, system clock, or random IDs. */
object ScheduleEngineCheck extends IOApp.Simple:
  private def at(hour: Int, minute: Int = 0): Instant = Instant.parse(f"2026-11-02T$hour%02d:$minute%02d:00Z")
  private def interval(a: Int, b: Int): TimeInterval = TimeInterval(at(a), at(b))
  private val id = ScheduleEventId(UUID.fromString("11111111-1111-4111-8111-111111111111"))
  private def once(i: TimeInterval): ScheduleEvent = ScheduleEvent(id, "Class", EventKind.Class, ZoneId.of("UTC"), Recurrence.Once(i.start, i.end))
  private def weekly(day: DayOfWeek = DayOfWeek.MONDAY, start: String = "09:00", end: String = "10:00", overnight: Boolean = false, from: String = "2026-01-01", until: Option[String] = None, zone: String = "Asia/Shanghai"): ScheduleEvent =
    ScheduleEvent(id, "Weekly", EventKind.Work, ZoneId.of(zone), Recurrence.Weekly(day, LocalTime.parse(start), LocalTime.parse(end), overnight, LocalDate.parse(from), until.map(LocalDate.parse)))
  private val window = interval(8, 18)
  private def free(xs: List[TimeInterval]) = E.available(window, xs).map(_.map(_.interval))
  private def day(date: String, zone: String): TimeInterval =
    val local = LocalDate.parse(date)
    val tz = ZoneId.of(zone)
    TimeInterval(local.atStartOfDay(tz).toInstant, local.plusDays(1).atStartOfDay(tz).toInstant)

  def run: IO[Unit] = IO.defer {
    val spring = day("2026-03-08", "America/New_York")
    val autumn = day("2026-11-01", "America/New_York")
    val monday = day("2026-11-02", "Asia/Shanghai")
    val gap = E.expand(List(weekly(DayOfWeek.SUNDAY, "02:30", "03:30", zone = "America/New_York")), spring)
    val overlap = E.expand(List(weekly(DayOfWeek.SUNDAY, "01:30", "02:30", zone = "America/New_York")), autumn)
    val checks = List(
      "no events" -> free(Nil).contains(List(window)),
      "one event" -> free(List(interval(9,10))).contains(List(interval(8,9),interval(10,18))),
      "separate events" -> free(List(interval(9,10),interval(11,12))).contains(List(interval(8,9),interval(10,11),interval(12,18))),
      "overlap" -> E.merge(List(interval(9,11),interval(10,12))).contains(List(interval(9,12))),
      "adjacent" -> E.merge(List(interval(9,10),interval(10,11))).contains(List(interval(9,11))),
      "contained" -> E.merge(List(interval(9,12),interval(10,11))).contains(List(interval(9,12))),
      "sort and merge" -> E.merge(List(interval(12,13),interval(9,10))).contains(List(interval(9,10),interval(12,13))),
      "outside ignored" -> free(List(interval(1,2),interval(20,21))).contains(List(window)),
      "fully occupied" -> free(List(window)).contains(Nil),
      "clip both ends" -> free(List(interval(1,9),interval(17,22))).contains(List(interval(9,17))),
      "half open at end" -> E.clip(interval(7,8),window).isEmpty,
      "half open at start" -> E.clip(interval(18,19),window).isEmpty,
      "invalid zero interval" -> E.validateInterval(interval(8,8)).isLeft,
      "invalid reversed interval" -> E.merge(List(interval(10,9))).isLeft,
      "invalid subtraction window" -> E.available(interval(9,8),Nil).isLeft,
      "one-time expansion" -> E.expand(List(once(interval(9,10))),window).exists(_.map(_.clipped)==List(interval(9,10))),
      "one-time clipping retains original" -> E.expand(List(once(interval(7,9))),window).exists(_.exists(o => o.interval==interval(7,9) && o.clipped==interval(8,9))),
      "one-time outside" -> E.expand(List(once(interval(1,2))),window).contains(Nil),
      "query bound" -> E.expand(Nil,TimeInterval(at(8),at(8).plus(Duration.ofDays(32)))).isLeft,
      "query bound exact" -> E.expand(Nil,TimeInterval(at(8),at(8).plus(Duration.ofDays(31)))).isRight,
      "Shanghai Monday" -> E.expand(List(weekly()),monday).exists(_.headOption.exists(_.interval.start==at(1))),
      "Singapore Monday" -> E.expand(List(weekly(zone="Asia/Singapore")),monday).exists(_.headOption.exists(_.interval.start==at(1))),
      "multiple weeks" -> E.expand(List(weekly()),TimeInterval(monday.start,monday.start.plus(Duration.ofDays(15)))).exists(_.size==3),
      "valid from inclusive" -> E.expand(List(weekly(from="2026-11-02",until=Some("2026-11-02"))),monday).exists(_.size==1),
      "before valid from" -> E.expand(List(weekly(from="2026-11-03")),monday).contains(Nil),
      "after valid until" -> E.expand(List(weekly(until=Some("2026-11-01"))),monday).contains(Nil),
      "invalid validity" -> E.validate(weekly(from="2026-11-03",until=Some("2026-11-02"))).isLeft,
      "previous-day overnight" -> E.expand(List(weekly(DayOfWeek.SUNDAY,"23:00","01:00",true)),monday).exists(_.headOption.exists(o=>o.clipped.start==monday.start && Duration.between(o.clipped.start,o.clipped.end).toMinutes==60)),
      "overnight in starting day" -> E.expand(List(weekly(start="23:00",end="01:00",overnight=true)),monday).exists(_.headOption.exists(o=>Duration.between(o.clipped.start,o.clipped.end).toMinutes==60)),
      "validity applies to start day" -> E.expand(List(weekly(DayOfWeek.SUNDAY,"23:00","01:00",true,until=Some("2026-11-01"))),monday).exists(_.size==1),
      "weekly zero rejected" -> E.validate(weekly(start="09:00",end="09:00")).isLeft,
      "weekly reversed rejected" -> E.validate(weekly(start="10:00",end="09:00")).isLeft,
      "weekly over 24h rejected" -> E.validate(weekly(start="09:00",end="10:00",overnight=true)).isLeft,
      "weekly exact 24h" -> E.validate(weekly(start="09:00",end="09:00",overnight=true)).isRight,
      "bad IANA zone" -> E.zone("Mars/Unknown").isLeft,
      "fixed offset not IANA" -> E.zone("+08:00").isLeft,
      "zero available minutes" -> E.available(window,List(window)).flatMap(E.availableMinutes).contains(0L),
      "ten minute availability" -> E.available(TimeInterval(at(8),at(8,10)),Nil).flatMap(E.availableMinutes).contains(10L),
      "thirty minute availability" -> E.available(TimeInterval(at(8),at(8,30)),Nil).flatMap(E.availableMinutes).contains(30L),
      "inside occupied event" -> E.available(window,List(interval(9,10))).exists(slots=>E.current(slots,at(9,30)).isEmpty),
      "current truncated by next event" -> E.available(window,List(interval(9,10))).exists(slots=>E.current(slots,at(8,30)).contains(AvailableTimeSlot(TimeInterval(at(8,30),at(9))))),
      "next slot after event" -> E.available(window,List(interval(9,10))).exists(slots=>E.next(slots,at(9,30)).contains(AvailableTimeSlot(interval(10,18)))),
      "at end is not current" -> E.current(List(AvailableTimeSlot(interval(8,9))),at(9)).isEmpty,
      "at start is current" -> E.current(List(AvailableTimeSlot(interval(8,9))),at(8)).isDefined,
      "no next after window" -> E.next(List(AvailableTimeSlot(window)),at(18)).isEmpty,
      "overlaps counted once" -> E.available(window,List(interval(9,11),interval(10,12))).flatMap(E.availableMinutes).contains(420L),
      "duplicate slots counted once" -> E.availableMinutes(List(AvailableTimeSlot(window),AvailableTimeSlot(window))).contains(600L),
      "fraction minutes summed before flooring" -> E.availableMinutes(List(AvailableTimeSlot(TimeInterval(at(8),at(8).plusSeconds(30))),AvailableTimeSlot(TimeInterval(at(9),at(9).plusSeconds(30))))).contains(1L),
      "DST gap clamps to first valid time" -> gap.exists(_.headOption.exists(o=>o.interval.start==Instant.parse("2026-03-08T07:00:00Z") && Duration.between(o.interval.start,o.interval.end).toMinutes==30)),
      "DST overlap earlier offset" -> overlap.exists(_.headOption.exists(o=>o.interval.start==Instant.parse("2026-11-01T05:30:00Z") && Duration.between(o.interval.start,o.interval.end).toMinutes==120)),
      "collapsed DST interval rejected" -> E.expand(List(weekly(DayOfWeek.SUNDAY,"02:10","02:50",zone="America/New_York")),spring).isLeft,
      "23 hour day" -> E.available(spring,Nil).flatMap(E.availableMinutes).contains(1380L),
      "25 hour day" -> E.available(autumn,Nil).flatMap(E.availableMinutes).contains(1500L),
      "DST full local day spans 25 hours" -> E.expand(List(weekly(DayOfWeek.SUNDAY,"00:00","00:00",true,zone="America/New_York")),autumn).exists(_.headOption.exists(o => Duration.between(o.interval.start,o.interval.end).toHours == 25)),
      "extreme query safely rejected" -> E.expand(List(weekly()),TimeInterval(Instant.MAX.minusSeconds(60),Instant.MAX)).isLeft,
      "availability range bounded" -> E.available(TimeInterval(at(8),at(8).plus(Duration.ofDays(32))),Nil).isLeft,
      "subsecond positive weekly event" -> E.validate(weekly(start="09:00:00.1",end="09:00:00.2")).isRight,
      "collapsed DST outside query ignored" -> E.expand(List(weekly(DayOfWeek.SUNDAY,"02:10","02:50",zone="America/New_York")),TimeInterval(spring.end.minusSeconds(3600),spring.end)).contains(Nil),
      "weekly JSON roundtrip" -> summon[Decoder[ScheduleEvent]].decodeJson(summon[Encoder[ScheduleEvent]].apply(weekly())).contains(weekly()),
      "once JSON roundtrip" -> summon[Decoder[ScheduleEvent]].decodeJson(summon[Encoder[ScheduleEvent]].apply(once(window))).contains(once(window)),
      "invalid IANA JSON rejected" -> summon[Decoder[ScheduleEvent]].decodeJson(summon[Encoder[ScheduleEvent]].apply(weekly()).mapObject(_.add("zoneId",Json.fromString("Mars/Unknown")))).isLeft,
      "ID uses existing UUID string convention" -> (summon[Encoder[ScheduleEventId]].apply(id) == Json.fromString(id.value.toString)),
      "invalid weekday JSON rejected" -> summon[Encoder[Recurrence]].apply(weekly().recurrence).hcursor.downField("Weekly").withFocus(_.mapObject(_.add("weekday",Json.fromInt(8)))).top.exists(json=>summon[Decoder[Recurrence]].decodeJson(json).isLeft),
      "input order does not affect occurrences" -> (E.expand(List(once(interval(9,10)),once(interval(11,12)).copy(id=ScheduleEventId(UUID.fromString("22222222-2222-4222-8222-222222222222")))),window)==E.expand(List(once(interval(11,12)).copy(id=ScheduleEventId(UUID.fromString("22222222-2222-4222-8222-222222222222"))),once(interval(9,10))),window)),
      "deterministic expansion" -> (gap==E.expand(List(weekly(DayOfWeek.SUNDAY,"02:30","03:30",zone="America/New_York")),spring))
    )
    val invariants = (0 to 9).toList.flatMap(a => (a+1 to 10).toList.map(b => (a,b))).map { case (a,b) =>
      val work=interval(8,18)
      val occupied=TimeInterval(at(8).plusSeconds(a*3600L),at(8).plusSeconds(b*3600L))
      E.available(work,List(occupied,occupied)).exists { slots =>
        val seconds=slots.map(s=>Duration.between(s.interval.start,s.interval.end).getSeconds).sum
        seconds+Duration.between(occupied.start,occupied.end).getSeconds==36000L &&
          slots.forall(s=>s.interval.end.isAfter(s.interval.start) && !s.interval.start.isBefore(work.start) && !s.interval.end.isAfter(work.end)) &&
          slots.sliding(2).forall(pair=>pair.size<2 || !pair.head.interval.end.isAfter(pair.last.interval.start))
      }
    }
    checks.traverse_ { case (label,ok) => IO.raiseUnless(ok)(new AssertionError(label)) *> IO.println(s"PASS: $label") } *>
      IO.raiseUnless(invariants.forall(identity))(new AssertionError("interval invariants")) *>
      IO.println(s"PASS: ${checks.size} named cases and ${invariants.size} invariant fixtures; no database access")
  }

