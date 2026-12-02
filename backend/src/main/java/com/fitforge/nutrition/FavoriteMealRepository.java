package com.fitforge.nutrition;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface FavoriteMealRepository extends JpaRepository<FavoriteMeal,Long>{List<FavoriteMeal> findByUserEmailOrderByNameAsc(String email);List<FavoriteMeal> findByUserIdOrderByNameAsc(Long userId);Optional<FavoriteMeal> findByIdAndUserEmail(Long id,String email);Optional<FavoriteMeal> findByIdAndUserId(Long id,Long userId);Optional<FavoriteMeal> findByUserEmailAndNameIgnoreCase(String email,String name);Optional<FavoriteMeal> findByUserIdAndNameIgnoreCase(Long userId,String name);}
