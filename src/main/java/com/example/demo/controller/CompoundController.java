package com.example.demo.controller;


import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.demo.dto.YearRow;
import com.example.demo.service.CompoundService;

@Controller
public class CompoundController {
	private final CompoundService service;
	public CompoundController(CompoundService service) {
		this.service =service;

	}
	@GetMapping("/")
	public String showFrom() {
		return "index";
	}

	//入力を受け取る
	@PostMapping("/calculate")
	public String calculate(

			@RequestParam(required = false) String investmentType,//投資方法
			@RequestParam double rate,//年率
			@RequestParam(required = false) Integer accumulationYears,//積立期間
			@RequestParam(required = false) Integer holdYears,//運用期間
			@RequestParam int times,//複利回数
			@RequestParam(required = false) Double principal,//一括投資額
			@RequestParam(required = false) Double monthlyAmount,//毎月の積立額
			@RequestParam String fundType,//投資対象

			RedirectAttributes redirectAttributes
			) {

		//★★★★★
		//nill対策
		if (accumulationYears == null) accumulationYears = 0;
		if (holdYears == null) holdYears = 0;
		if (principal == null) principal = 0.0;
		if (monthlyAmount == null) monthlyAmount = 0.0;


		//★★★★★
		// 投資方法が入力されているか確認
		if (investmentType == null || investmentType.isBlank()) {
			redirectAttributes.addFlashAttribute("errorMessage","投資方法を選択してください。");
			return "redirect:/";
		}

		//★★★★★
		//一括投資が選択された時の条件
		if ("lump".equals(investmentType)) {
			//一括投資額は必須にする
			if (principal == null || principal <= 0) {
				redirectAttributes.addFlashAttribute("errorMessage","一括投資額は 1 円以上を入力してください。" );
				return "redirect:/";
			}
			//一括投資の運用期間は必須にする
			if (holdYears <= 0) {
				redirectAttributes.addFlashAttribute("errorMessage","一括投資の場合、運用期間は 1 年以上を指定してください。");
				return "redirect:/";
			}
			//★★★★★
			//積立投資が選択された時の条件
		} else if ("monthly".equals(investmentType)) {
			//毎月の投資額は必須にする
			if (monthlyAmount == null || monthlyAmount <= 0) {
				redirectAttributes.addFlashAttribute("errorMessage","毎月の投資額は 1 円以上を入力してください。" );
				return "redirect:/";
			}
			//積立期間は必須にする
			if (accumulationYears <= 0) {
				redirectAttributes.addFlashAttribute("errorMessage","積立投資の場合、積立期間は 1 年以上を指定してください。");
				return "redirect:/";
			}
		}

		//一括投資の時は毎月の投資額は0として扱う
		if ("lump".equals(investmentType)) {
			monthlyAmount = 0.0;
		}


		//★★★★★
		//投資対象の選択（オルカンかs&p500かその他か）
		String fundLabel;

		switch (fundType) {
		case "allcountry":
			fundLabel = "オルカン（全世界株式）";
			break;
		case "sp500":
			fundLabel = "S&P500（全米株式）";
			break;
		case "other":
			fundLabel = "その他";
			break;
		default:
			fundLabel = "未選択";
		}
		//投資対象の選択
		redirectAttributes.addFlashAttribute("fundLabel", fundLabel);


		//★★★★★
		//利率を計算時に5 → 0.05 に変換
		double rateDecimal = rate / 100.0;
		// 年率が0.1％以上20％以下で入力されているか確認
		if (rate <= 0 || rate > 20) {
			redirectAttributes.addFlashAttribute("errorMessage","想定リターン（年率）は 0.1% 以上 20% 以下で入力してください。");
			return "redirect:/";
		}

		//★★★★★
		//将来の評価額
		double futureValue;
		//投資総額
		long totalInvestment;


		//★★★★★
		//メイン計算、一括投資の場合は既存の計算式で一発計算
		if ("lump".equals(investmentType)) {
			int totalYears = accumulationYears + holdYears;
			futureValue = service.calculate(principal, rateDecimal, totalYears, 1);
			totalInvestment = Math.round(principal);

		} else { 
			//メイン計算、積立投資の場合はリターンが年ごとに少しずつ増えるように
			//運用中の資産額
			double amount = 0;
			//毎月積み立てをしているけど、年末にまとめて積み立てた場合と同じ効果になるように、“少しだけ調整（補正）した年間積立額
			double adjustedAnnual =
					monthlyAmount * 12 * Math.pow(1 + rateDecimal, 0.5);

			// 年末にまとめて積立（半年補正なし）
			for (int i = 1; i <= accumulationYears; i++) {
				amount = amount * (1 + rateDecimal);   // ① 1年運用
				amount += adjustedAnnual;          // ② 年末に積立
			}

			// 積立期間が終了後の放置期間
			amount = amount * Math.pow(1 + rateDecimal, holdYears);
			//将来の評価額を確定
			futureValue = amount;
			//実際に投資した元本を計算
			totalInvestment =
					Math.round(monthlyAmount * 12 * accumulationYears);
		}


		//★★★★★
		//投資方法の選択（一括投資or積立投資）
		redirectAttributes.addFlashAttribute(
				"investmentType",
				"lump".equals(investmentType) ? "一括投資" : "積み立て投資");
		//想定リターン（年率）
		redirectAttributes.addFlashAttribute(
				"rate", rate + " %");
		//積立期間
		redirectAttributes.addFlashAttribute(
				"accumulationYears", accumulationYears + " 年");
		//運用期間
		redirectAttributes.addFlashAttribute(
				"holdYears", holdYears + " 年");
		//複利回数
		redirectAttributes.addFlashAttribute(
				"times", times + " 回 / 年");


		//★★★★★
		//結果ページに表示する各金額について
		//結果ページに表示する四捨五入後の最終資産
		long futureRounded = Math.round(futureValue);
		//結果ページに表示する増加額（リターン総額）
		long increase = futureRounded - totalInvestment;
		//3桁ごとにカンマを入れる
		NumberFormat nf = NumberFormat.getInstance();
		//「○年後」という表示文言
		String yearsLabel;

		//★★★★★
		//結果ページに表示する〇年後表示について
		//一括投資 → 運用期間のみ
		if ("lump".equals(investmentType)) {
			yearsLabel = holdYears + " 年後";
		} else {
			//積み立て投資 → 積立期間 + 運用期間
			int totalYears = accumulationYears + holdYears;
			yearsLabel = totalYears + " 年後";
		}

		//〇年後の表示
		redirectAttributes.addFlashAttribute("yearsLabel", yearsLabel);

		//最終的な資産額
		redirectAttributes.addFlashAttribute(
				"result", nf.format(futureRounded) + " 円");
		//増えた金額（リターン額）
		redirectAttributes.addFlashAttribute(
				"increase", nf.format(increase) + " 円");
		//投資した元本の合計
		redirectAttributes.addFlashAttribute(
				"principal", nf.format(totalInvestment) + " 円");


		//★★★★★
		//年次運用収益詳細

		//年ごとの結果を文字列で並べる箱
		List<String> yearlyData = new ArrayList<>();

		//現在の運用資産額
		double amount = ("lump".equals(investmentType)) ? principal : 0;
		//積立（補正後）で入れた金額の累計
		double invested = ("lump".equals(investmentType)) ? principal : 0;
		//前年末の資産額（前年差計算用）
		double previous = amount;

		//毎月積立を「年末にまとめて入れた」扱いにするための補正金額
		double adjustedAnnual =
				monthlyAmount * 12 * Math.pow(1 + rateDecimal, 0.5);
		//積立期間＋運用期間を「1年ずつ」処理する
		for (int i = 1; i <= (accumulationYears + holdYears); i++) {

			// ① 1年運用
			amount = amount * (1 + rateDecimal);
			// ② 年末に積立（積立期間のみ）
			if ("monthly".equals(investmentType) && i <= accumulationYears) {
				amount += adjustedAnnual;
				invested += adjustedAnnual;
			}
			//年末時点の資産額
			long current = Math.round(amount);
			// その年の入金額
			long yearlyContribution =("monthly".equals(investmentType) 
					&& i <= accumulationYears)? Math.round(adjustedAnnual): 0;
			// その年に実際に入れた金額
			long actualContributionThisYear =("monthly".equals(investmentType) 
					&& i <= accumulationYears)? Math.round(monthlyAmount * 12): 0;
			//1年あたり増加（利息のみ）
			long yearlyIncrease =
					current - Math.round(previous) - actualContributionThisYear;

			//累計の増加額を計算
			// 実際に入れた元本の累計
			long investedActual =Math.round(monthlyAmount * 12 * accumulationYears);

			if ("lump".equals(investmentType)) {
				//一括投資：元本は最初から変わらない
				investedActual = Math.round(principal);
			} else {
				//積み立て投資：年ごとに元本が増える
				investedActual =Math.round(monthlyAmount * 12 * Math.min(i, accumulationYears));
			}

			//累計の増加額
			long totalIncrease;

			if ("lump".equals(investmentType)) {
				//一括投資：元本は常に一定
				totalIncrease = current - Math.round(principal);
			} else if (i == accumulationYears + holdYears) {
				//積立投資・最終年は「増えた金額」と一致
				totalIncrease = increase;
			} else {
				// ✅ 積立投資・途中年
				long investedActual2 =
						Math.round(monthlyAmount * 12 * Math.min(i, accumulationYears));

				totalIncrease = current - investedActual2;
			}

			// ✅ 2桁揃え：1桁年のときは空白を入れそろえる
			String yearLabel =
					(i < 10 ? "&nbsp;&nbsp;" : "") + i + "年目 : ";
			//※ 年数 : 元本+運用収益 ( 1年あたりの運用収益 / トータルの運用収益 )の表示

			String line = yearLabel
					+ nf.format(current) + " 円"
					+ " (<span style='color:#b71c1c;'>+</span>"
					+ nf.format(yearlyIncrease)
					+ "円 / <span style='color:#b71c1c;'>+</span>"
					+ nf.format(totalIncrease)
					+ "円)";

			yearlyData.add(line);
			previous = amount;
		}

		redirectAttributes.addFlashAttribute("yearlyData", yearlyData);

		//★★★★★
		// 比較表示（積立投資のときだけ）
		if ("monthly".equals(investmentType)) {

			//積立投資で「実際に支払った総額（元本）」
			double total = monthlyAmount * 12 * accumulationYears;
			//ひとつ前のの金額を、最初に一括投資して、積立期間と同じ年数だけ運用した途中結果
			double temp = service.calculate(total, rateDecimal, accumulationYears, 1);
			//tempをさらに“積立後の運用期間”分運用した最終結果
			double otherResult = temp * Math.pow(1 + rateDecimal, holdYears);
			//ひとつ前の円単位に丸めた「表示用の最終資産」
			long otherRounded = Math.round(otherResult);
			//比較用（一括投資）の元本
			long otherPrincipal = Math.round(total);
			//比較用（一括投資）の増えた金額（利益）
			long otherIncrease = otherRounded - otherPrincipal;

			//比較用（一括投資）の最終資産額
			redirectAttributes.addFlashAttribute("otherResult", nf.format(otherRounded) + " 円");
			//比較用（一括投資）の元本（実際に払った金額）
			redirectAttributes.addFlashAttribute("otherPrincipal", nf.format(otherPrincipal) + " 円");
			//一括投資で増えた金額（利益）
			redirectAttributes.addFlashAttribute("otherIncrease", nf.format(otherIncrease) + " 円");
			//比較対象は「一括投資」
			redirectAttributes.addFlashAttribute("otherType", "一括投資");

			//どちらが何円多いか（差額）

			long diff = Math.abs(futureRounded - otherRounded);

			String messageBefore;
			String diffText = nf.format(diff) + " 円";
			String messageAfter;

			if (futureRounded > otherRounded) {
				messageBefore = "積立投資のほうが一括投資より";
				messageAfter = "多くなります";
			} else {
				messageBefore = "一括投資の場合、積立投資より最終資産が";
				messageAfter = "多くなります";
			}

			redirectAttributes.addFlashAttribute("messageBefore", messageBefore);
			redirectAttributes.addFlashAttribute("differenceAmount", diffText);
			redirectAttributes.addFlashAttribute("messageAfter", messageAfter);}


		//★★★★★
		// 比較の年次運用収益詳細（積立投資のときだけ）
		List<String> lumpYearlyData = new ArrayList<>();

		if ("monthly".equals(investmentType)) {

			double lumpAmount;
			if (principal != null && principal > 0) {
				lumpAmount = principal;
			} else {
				lumpAmount = monthlyAmount * 12 * accumulationYears;
			}
			double lumpCurrent = lumpAmount;
			double lumpPrevious = lumpAmount;
			int totalYears = accumulationYears + holdYears;

			for (int i = 1; i <= totalYears; i++) {
				// 1年運用
				lumpCurrent = lumpCurrent * (1 + rateDecimal);
				long current = Math.round(lumpCurrent);
				long yearlyIncrease =current - Math.round(lumpPrevious);
				long totalIncrease =current - Math.round(lumpAmount);

				// 積立側と同じ年数フォーマット
				String yearLabel =(i < 10 ? "&nbsp;&nbsp;" : "") + i + "年目 : ";
				//※ 年数 : 元本+運用収益 ( 1年あたりの運用収益 / トータルの運用収益 )

				String line = yearLabel
						+ nf.format(current) + " 円"
						+ " (<span style='color:#b71c1c;'>+</span>"
						+ nf.format(yearlyIncrease)
						+ "円 / <span style='color:#b71c1c;'>+</span>"
						+ nf.format(totalIncrease)
						+ "円)";

				lumpYearlyData.add(line);
				lumpPrevious = lumpCurrent;
			}

			redirectAttributes.addFlashAttribute("lumpYearlyData", lumpYearlyData);
		}

		//★★★★★
		//一括と積み立ての結果の切り替え表示

		if ("lump".equals(investmentType)) {
			//今回は一括投資の結果
			redirectAttributes.addFlashAttribute("displayType", "lump");
		} else {
			//今回は積立投資の結果
			redirectAttributes.addFlashAttribute("displayType", "monthly");

			//積立専用
			long total = Math.round(monthlyAmount * 12 * accumulationYears);
			// 毎月の積立額を画面に渡す
			redirectAttributes.addFlashAttribute("monthlyAmount", nf.format(monthlyAmount) + " 円");
			//総投資額を画面に渡す
			redirectAttributes.addFlashAttribute("totalAmount", nf.format(total) + " 円");
		}

		//★★★★★
		//グラフ作成

		List<YearRow> yearlyTable = new ArrayList<>();

		int totalYears = accumulationYears + holdYears;
		double runningAmount;
		long principalTotal;

		// 投資方法で初期値を分ける
		if ("lump".equals(investmentType)) {
			//一括なら最初に全額入れる
			runningAmount = principal;
			principalTotal = Math.round(principal);
		} else {
			//積立ならなにも入れない
			runningAmount = 0;
			principalTotal = 0;
		}

		for (int i = 1; i <= totalYears; i++) {

			// 1年運用
			runningAmount *= (1 + rateDecimal);

			// 積立期間中のみ元本追加
			if ("monthly".equals(investmentType) && i <= accumulationYears) {
				principalTotal += Math.round(monthlyAmount * 12);
				runningAmount += monthlyAmount * 12 * Math.pow(1 + rateDecimal, 0.5);
			}
			//元本に利息を加える
			long amountRounded = Math.round(runningAmount);
			//収益を出す（今の資産 − 実際に払ったお金）
			long gain = amountRounded - principalTotal;

			yearlyTable.add(
					new YearRow(
							i,
							principalTotal,
							amountRounded,
							gain
							)
					);
		}
		// result.htmlでグラフとして表示される
		redirectAttributes.addFlashAttribute("yearlyTable", yearlyTable);


		//★★★★★
		//比較用グラフ作成（積立選択時のみ）
		List<String> chartLabelsLump = new ArrayList<>();
		List<Long> chartPrincipalLump = new ArrayList<>();
		List<Long> chartGainLump = new ArrayList<>();

		if ("monthly".equals(investmentType)) {

			//積立と同じ総投資額を、一括で最初に投資
			long lumpPrincipal =Math.round(monthlyAmount * 12 * accumulationYears);
			double runningAmount2= lumpPrincipal;
			int totalYears2 = accumulationYears + holdYears;

			for (int i = 1; i <= totalYears2; i++) {

				// 1年運用
				runningAmount2 *= (1 + rateDecimal);
				long amountRounded = Math.round(runningAmount2);
				long gain = amountRounded - lumpPrincipal;

				chartLabelsLump.add(i + "年目");
				chartPrincipalLump.add(lumpPrincipal); // ✅ 元本は固定
				chartGainLump.add(gain);
			}
			redirectAttributes.addFlashAttribute("chartLabelsLump", chartLabelsLump);
			redirectAttributes.addFlashAttribute("chartPrincipalLump", chartPrincipalLump);
			redirectAttributes.addFlashAttribute("chartGainLump", chartGainLump);
		}


		//★★★★★
		//グラフの共通設定（カーソルを当てると詳細表示）

		//年数（labels） ：1年, 2年, 3年
		List<String> chartLabels = new ArrayList<>();
		//元本（principal）：100万, 200万, 300万
		List<Long> chartPrincipal = new ArrayList<>();
		//利益（gain）：10万, 30万, 70万
		List<Long> chartGain = new ArrayList<>();

		// 1年ごとのデータを1つずつ取り出す
		for (YearRow row : yearlyTable) {
			chartLabels.add(row.getYear() + "年目");
			chartPrincipal.add(row.getPrincipal());
			chartGain.add(row.getGain());
		}

		redirectAttributes.addFlashAttribute("chartLabels", chartLabels);
		redirectAttributes.addFlashAttribute("chartPrincipal", chartPrincipal);
		redirectAttributes.addFlashAttribute("chartGain", chartGain);

		return "redirect:/result";
	}



	@GetMapping("/result")
	public String showResult() {
		return "result";
	}
}
