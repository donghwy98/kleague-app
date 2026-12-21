package com.kleague.repository;

/** 경기장별 방문 횟수 조회 결과 (인터페이스 기반 Projection) */
public interface StadiumVisit {

    String getStadium();

    Long getVisits();
}
