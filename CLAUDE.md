# 小説書き出しクイズ

## 概要
小説の書き出し（冒頭の一節）を表示し、4択で「作品名＋著者」を当てるWebクイズゲーム。
個人開発の学習プロジェクト。将来的に独自ドメインで公開し、Google AdSenseで広告収益化を目指す。

## 目的（重要）
- 一番の目的は **自己研鑽**（設計・技術・インフラを理解すること）。
- コードとコマンドは Claude が書いて実行し、ユーザーは方針確認と承認を行う。
  - 実装前に方針・設計を短く説明し、確認を取る
  - 一度に大量に書かず、小さな単位で進める（各ステップで何をしたか分かるように）
  - 新しい概念（JPA、Flyway、CORS、systemd など）は「なぜそうするか」を添える
  - 費用・会員登録・PC やサーバーへの影響がある操作は、事前に説明して許可を取る

## 技術スタック
- バックエンド: Java 25（Eclipse Temurin）/ Spring Boot（Initializr の最新安定版）
  - 依存: Spring Web, Spring Data JPA, PostgreSQL Driver, Flyway, Validation
- DB: PostgreSQL（ローカルは Docker で起動）
- フロント: `src/main/resources/static` の HTML + JavaScript（jar ひとつでデプロイできる構成）
- テスト: JUnit
- エディタ: VSCode

## 設計方針
- 作品データは **青空文庫など著作権の切れた作品のみ**（AdSense ポリシー対策。現代作品の書き出しは載せない）
- 主なテーブル: works（作品名・著者・書き出し本文）。作品ごとの解説ページ（あらすじ・作家紹介・読みどころを自分の言葉で）も持てる形にする
- API 例:
  - `GET /api/quiz` … 書き出し＋選択肢4つを返す（正解は含めない）
  - `POST /api/quiz/answer` … サーバー側で正誤判定
- 不正解の選択肢は他作品からランダムに3つ選ぶ（重複なし）
- データ投入は Flyway のマイグレーション SQL で行う

## 公開・インフラ
- 本番: Amazon Lightsail 1台（Spring Boot + PostgreSQL 同居）
  - Ubuntu / jar を systemd でサービス化 / Nginx リバースプロキシ / Let's Encrypt で HTTPS
- 独自ドメインを取得（AdSense 審査に必要）。プライバシーポリシーページも用意する
- 別途、学習のために EC2 + RDS + S3 構成を一時的に作って壊す予定（できれば Terraform）
- AWS Budgets で予算アラートを設定する

## 進め方
1. ローカル開発環境（JDK, VSCode 拡張, Docker, Git）
2. Spring Initializr でプロジェクト作成・DB 設計
3. 作品データ（青空文庫から 30〜50 作品）
4. API 実装とテスト
5. 画面（クイズ・解説ページ）
6. Lightsail へデプロイ・ドメイン・HTTPS
7. 解説ページを充実させて AdSense 申請
