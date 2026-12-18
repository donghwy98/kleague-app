package com.kleague.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "team",
        uniqueConstraints = @UniqueConstraint(name = "uk_team_external_id", columnNames = "external_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** API-Football의 팀 id. 같은 팀을 다시 받아도 중복 저장하지 않기 위한 기준. */
    @Column(name = "external_id", nullable = false)
    private Long externalId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 20)
    private String shortName;

    @Column(length = 500)
    private String logoUrl;

    @Column(length = 100)
    private String stadium;

    private Team(Long externalId, String name, String shortName, String logoUrl, String stadium) {
        this.externalId = externalId;
        this.name = name;
        this.shortName = shortName;
        this.logoUrl = logoUrl;
        this.stadium = stadium;
    }

    public static Team create(Long externalId, String name, String shortName, String logoUrl, String stadium) {
        return new Team(externalId, name, shortName, logoUrl, stadium);
    }

    /** 팀 목록 동기화에서 받은 전체 정보로 갱신 */
    public void update(String name, String shortName, String logoUrl, String stadium) {
        this.name = name;
        this.shortName = shortName;
        this.logoUrl = logoUrl;
        this.stadium = stadium;
    }

    /** 경기·순위 응답에는 이름과 로고만 있으므로 그 둘만 갱신 */
    public void updateBasic(String name, String logoUrl) {
        if (name != null) {
            this.name = name;
        }
        if (logoUrl != null) {
            this.logoUrl = logoUrl;
        }
    }
}
