package com.example.demo.service;

import org.springframework.stereotype.Service;

@Service
public class CompoundService {
	// 既存：一括投資
	   public double calculate(double principal, double rate, int years, int times) {
	       
//年数を０と入力された時の対策
		   if (times == 0) {
		        throw new IllegalArgumentException("複利回数は1以上にしてください");
		   }

		   return principal * Math.pow(1 + rate / times, times * years);

	   
}

	   // ✅ 新規：積み立て投資（毎年積み立て）
	  /*    public double calculateMonthlyInvestment(
	              double monthlyAmount,
	              double rate,
	              int years
	      ) {
	          double total = 0.0;

	          for (int year = 1; year <= years; year++) {
	              // 毎年12か月分を積み立て
	              total += monthlyAmount * 12;

	              // 年末に利息を付ける
	              total *= (1 + rate);
	          }

	          return total;
	      }
	      */
}

	 