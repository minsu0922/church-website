package com.church.website.repository;

import com.church.website.entity.SiteMenu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SiteMenuRepository extends JpaRepository<SiteMenu, Long> {
    List<SiteMenu> findAllByOrderByDisplayOrderAscIdAsc();
}
