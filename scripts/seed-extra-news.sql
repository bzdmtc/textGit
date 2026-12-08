-- 补充演示数据：考研资讯（文章）+ 备考资料 + 首页 Banner
-- 幂等脚本，可重复执行（按标题判重）。
-- 执行：sqlcmd -S localhost -E -C -b -f 65001 -d smart_learning -i scripts/seed-extra-news.sql
SET NOCOUNT ON;
SET XACT_ABORT ON;

/* ============ 考研资讯 / 复习经验 / 政策解读 ============ */

-- 考研资讯
IF NOT EXISTS (SELECT 1 FROM article WHERE title = N'2027 考研择校指南：从专业、城市到报录比')
    INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
    SELECT c.id, N'2027 考研择校指南：从专业、城市到报录比',
           N'先定专业方向，再看城市与院校层次，最后用报录比和分数线校准目标。',
           '/seed/article-1.svg',
           N'<h2>一、先定专业，再选学校</h2><p>择校的第一步不是看排名，而是确认专业方向：本专业深造、跨专业还是考专硕。专业决定了考试科目，也决定了后续复习的时间投入。</p><h2>二、城市与就业</h2><p>读研城市往往与实习、就业机会强相关。如果目标是互联网、金融、传媒等行业，优先考虑产业资源集中的城市；如果目标是学术深造，则更应关注导师方向与学科评估结果。</p><h2>三、用数据校准目标</h2><ul><li>看近三年复试分数线走势，判断热度是否持续上升；</li><li>看报录比与招生人数，评估竞争强度；</li><li>看考试科目是否匹配自己的优势，例如数学基础弱可考虑不考数学的专业。</li></ul><p>建议准备 2-3 所梯度院校：冲刺、稳妥、保底各一所，等到正式报名前根据模考成绩最终确定。</p>',
           N'智学考研教研组', 'PUBLISHED', SYSUTCDATETIME(), 328, NULL
    FROM article_category c WHERE c.name = N'考研资讯';

IF NOT EXISTS (SELECT 1 FROM article WHERE title = N'2027 考研报名流程与关键时间节点')
    INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
    SELECT c.id, N'2027 考研报名流程与关键时间节点',
           N'预报名、正式报名、现场确认、打印准考证，每一步都别错过。',
           '/seed/article-1.svg',
           N'<h2>报名流程</h2><ol><li><strong>预报名：</strong>通常在 9 月下旬，主要面向应届生，信息可在正式报名时修改。</li><li><strong>正式报名：</strong>10 月中下旬，所有考生均需完成，逾期不再补报。</li><li><strong>网上确认：</strong>11 月上旬，按要求上传身份证、学历证明和电子照片。</li><li><strong>打印准考证：</strong>初试前一周左右开放，建议多打印几份备用。</li></ol><h2>常见问题</h2><p>报考点选择以户籍或工作所在地为准；往届生异地报考需准备居住证或社保证明。报名信息提交后，招生单位、考试方式等关键字段不能修改，填写时务必核对。</p>',
           N'智学考研教研组', 'PUBLISHED', SYSUTCDATETIME(), 256, NULL
    FROM article_category c WHERE c.name = N'考研资讯';

IF NOT EXISTS (SELECT 1 FROM article WHERE title = N'2025 考研国家线解读：涨跌背后的信号')
    INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
    SELECT c.id, N'2025 考研国家线解读：涨跌背后的信号',
           N'分数线变化与报考人数、招生计划、试题难度密切相关。',
           '/seed/article-3.svg',
           N'<h2>整体趋势</h2><p>2025 年考研报名人数继续回落，部分学科国家线出现小幅下调，但热门院校和热门专业的复试线依然坚挺，说明“整体降温、局部内卷”的格局仍在延续。</p><h2>对考生的启示</h2><ul><li>过国家线只是第一步，热门院校的院线往往高出国家线几十分；</li><li>不要只盯总分，单科线同样会卡人，尤其是英语和数学；</li><li>调剂竞争加剧，提前了解目标院校的调剂政策和往年缺额。</li></ul><p>国家线公布后，建议立即对照自己的分数，判断处于“稳进复试、擦线、需调剂”哪一档，并分别制定应对方案。</p>',
           N'智学考研教研组', 'PUBLISHED', SYSUTCDATETIME(), 412, NULL
    FROM article_category c WHERE c.name = N'考研资讯';

-- 复习经验
IF NOT EXISTS (SELECT 1 FROM article WHERE title = N'英语二从 60 分到 80 分：阅读与写作提分路径')
    INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
    SELECT c.id, N'英语二从 60 分到 80 分：阅读与写作提分路径',
           N'阅读靠精读与错题归因，写作靠模板内化与批改。',
           '/seed/article-2.svg',
           N'<h2>阅读：从做题到精读</h2><p>每篇真题至少做三遍：第一遍限时模拟，第二遍逐句翻译并标出生词和长难句，第三遍分析每个选项为什么对、为什么错。错题按“词汇、语法、逻辑、选项陷阱”四类归因，比单纯刷题更有效。</p><h2>写作：模板要内化</h2><p>小作文掌握书信和通知的固定结构，大作文准备图表描述和观点论证两套框架。模板背熟之后，每周至少手写两篇并找人批改，重点关注语法错误和句式多样性。</p><h2>时间分配</h2><p>基础阶段每天 1.5 小时词汇 + 长难句，强化阶段每天 2 小时阅读真题，冲刺阶段整卷模考并复盘。</p>',
           N'陈老师', 'PUBLISHED', SYSUTCDATETIME(), 534, NULL
    FROM article_category c WHERE c.name = N'复习经验';

IF NOT EXISTS (SELECT 1 FROM article WHERE title = N'数学三复习顺序：基础、强化、冲刺怎么安排')
    INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
    SELECT c.id, N'数学三复习顺序：基础、强化、冲刺怎么安排',
           N'先高数后线代再概率，基础阶段重概念，强化阶段重题型。',
           '/seed/article-2.svg',
           N'<h2>基础阶段（3-6 月）</h2><p>按高等数学、线性代数、概率论与数理统计的顺序推进。每学完一章，完成课后基础题并整理错题，目标是理解定义、定理和常用公式的来龙去脉。</p><h2>强化阶段（7-9 月）</h2><p>按题型专题训练，例如极限、中值定理、二重积分、特征值、参数估计等。每个专题总结常见解法和易错点，配合强化讲义和真题分类练习。</p><h2>冲刺阶段（10-12 月）</h2><p>以历年真题和模拟卷为主，严格限时，训练答题顺序和计算准确率。每天保留固定时间复盘错题，避免同类错误重复出现。</p>',
           N'刘老师', 'PUBLISHED', SYSUTCDATETIME(), 467, NULL
    FROM article_category c WHERE c.name = N'复习经验';

IF NOT EXISTS (SELECT 1 FROM article WHERE title = N'管理类联考 199 三个月冲刺计划')
    INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
    SELECT c.id, N'管理类联考 199 三个月冲刺计划',
           N'数学抓基础模型，逻辑按题型突破，写作提前成文。',
           '/seed/article-2.svg',
           N'<h2>第一个月：数学与逻辑打底</h2><p>数学部分重点复习算术、代数、几何和数据分析的基础模型，每天 30 道题保持手感；逻辑部分先学形式逻辑，掌握命题推理和真假话问题。</p><h2>第二个月：论证与写作</h2><p>逻辑进入论证推理专项，重点训练削弱、加强、假设和解释题。写作开始练习论证有效性分析，掌握“找漏洞—分析漏洞—总结”的三段式结构。</p><h2>第三个月：全真模考</h2><p>每周两套完整模考，严格按 3 小时限时。重点训练时间分配：数学 60 分钟、逻辑 50 分钟、写作 60 分钟，留 10 分钟检查。</p>',
           N'赵老师', 'PUBLISHED', SYSUTCDATETIME(), 289, NULL
    FROM article_category c WHERE c.name = N'复习经验';

IF NOT EXISTS (SELECT 1 FROM article WHERE title = N'法硕（非法学）跨考：专业课背诵与案例训练')
    INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
    SELECT c.id, N'法硕（非法学）跨考：专业课背诵与案例训练',
           N'以考试分析为纲，法条与案例结合，主观题按点作答。',
           '/seed/article-2.svg',
           N'<h2>资料选择</h2><p>以《考试分析》为核心，配合历年真题和法条汇编。不要贪多，先把考试分析吃透，再补充讲义和案例。</p><h2>背诵方法</h2><p>刑法和民法重在理解构成要件与法律关系，综合课重在记忆。建议按“概念—构成要件—法律后果—典型案例”四步整理笔记，每天滚动复习前一天内容。</p><h2>主观题训练</h2><p>答题时先写结论，再列要点，最后结合案情展开。平时练习要动笔写完整答案，避免只看不写。考前至少完整模拟三次主观题。</p>',
           N'孙老师', 'PUBLISHED', SYSUTCDATETIME(), 356, NULL
    FROM article_category c WHERE c.name = N'复习经验';

IF NOT EXISTS (SELECT 1 FROM article WHERE title = N'教育学 333 背诵方法：框架 + 关键词 + 输出')
    INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
    SELECT c.id, N'教育学 333 背诵方法：框架 + 关键词 + 输出',
           N'先搭框架，再填关键词，最后用自己的话输出。',
           '/seed/article-2.svg',
           N'<h2>第一步：搭框架</h2><p>教育学原理、中外教育史、教育心理学分别整理思维导图。原理按“教育与人、教育与社会、课程、教学、德育”展开；教育史按时间线和人物专题；教育心理学按学习理论、动机理论、发展理论组织。</p><h2>第二步：填关键词</h2><p>每个知识点提炼 3-5 个关键词，背诵时先复述关键词，再扩展成完整句子。避免逐字死记，重点是把逻辑讲清楚。</p><h2>第三步：输出</h2><p>每周选 2-3 道主观题限时作答，写完后对照参考答案补充遗漏点。输出能暴露“以为自己会了”的假象，是提分最快的环节。</p>',
           N'周老师', 'PUBLISHED', SYSUTCDATETIME(), 298, NULL
    FROM article_category c WHERE c.name = N'复习经验';

-- 政策解读
IF NOT EXISTS (SELECT 1 FROM article WHERE title = N'复试与调剂全流程：时间节点与准备清单')
    INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
    SELECT c.id, N'复试与调剂全流程：时间节点与准备清单',
           N'初试成绩公布后，复试和调剂要同步准备。',
           '/seed/article-3.svg',
           N'<h2>时间节点</h2><ul><li><strong>2 月中下旬：</strong>初试成绩公布；</li><li><strong>3 月中旬：</strong>国家线公布，34 所自划线院校陆续公布院线；</li><li><strong>3 月下旬-4 月：</strong>复试与调剂系统开放；</li><li><strong>4 月底：</strong>录取工作基本结束。</li></ul><h2>复试准备</h2><p>提前准备中英文自我介绍、本科成绩单、科研或实习经历；复习专业课核心概念，关注学科前沿和导师研究方向。线上复试要提前测试设备和网络。</p><h2>调剂策略</h2><p>国家线公布后立即筛选有缺额的院校，按“专业匹配度、院校层次、地理位置”排序，主动联系研招办和导师。调剂系统开放后尽早填报，注意锁定时间。</p>',
           N'智学考研教研组', 'PUBLISHED', SYSUTCDATETIME(), 501, NULL
    FROM article_category c WHERE c.name = N'政策解读';

IF NOT EXISTS (SELECT 1 FROM article WHERE title = N'考研初试成绩公布后，如何判断能否进复试')
    INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
    SELECT c.id, N'考研初试成绩公布后，如何判断能否进复试',
           N'对照院线、排名和招生计划，分三档制定策略。',
           '/seed/article-3.svg',
           N'<h2>三种情况</h2><ul><li><strong>明显高于往年院线：</strong>全力准备复试，同时关注导师信息；</li><li><strong>在往年院线附近：</strong>复试和调剂同步准备，两手都要抓；</li><li><strong>低于往年院线但过国家线：</strong>重点转向调剂，尽快收集缺额信息。</li></ul><h2>信息渠道</h2><p>以目标院校研究生院官网和研招网为准，不要轻信非官方群聊和所谓“内部消息”。部分院校会公布初试排名，可结合招生计划估算复试名额。</p><h2>心态建议</h2><p>成绩不理想不等于没有机会，调剂和二战都是选项。先冷静评估自己的分数、专业竞争力和时间成本，再做决定。</p>',
           N'智学考研教研组', 'PUBLISHED', SYSUTCDATETIME(), 377, NULL
    FROM article_category c WHERE c.name = N'政策解读';

/* ============ 备考资料 ============ */
IF NOT EXISTS (SELECT 1 FROM material WHERE title = N'考研政治核心考点背诵手册')
    INSERT INTO material (title, subject, file_url, file_size, download_count, status, owner_user_id)
    VALUES (N'考研政治核心考点背诵手册', N'政治', '/seed/kaoyan-notes.txt', 3072, 186, 'ACTIVE', NULL);

IF NOT EXISTS (SELECT 1 FROM material WHERE title = N'考研英语二高频词汇表')
    INSERT INTO material (title, subject, file_url, file_size, download_count, status, owner_user_id)
    VALUES (N'考研英语二高频词汇表', N'英语', '/seed/kaoyan-notes.txt', 2560, 152, 'ACTIVE', NULL);

IF NOT EXISTS (SELECT 1 FROM material WHERE title = N'管理类联考数学公式速查')
    INSERT INTO material (title, subject, file_url, file_size, download_count, status, owner_user_id)
    VALUES (N'管理类联考数学公式速查', N'管综', '/seed/kaoyan-notes.txt', 2048, 97, 'ACTIVE', NULL);

IF NOT EXISTS (SELECT 1 FROM material WHERE title = N'法硕联考主观题答题模板')
    INSERT INTO material (title, subject, file_url, file_size, download_count, status, owner_user_id)
    VALUES (N'法硕联考主观题答题模板', N'法硕', '/seed/kaoyan-notes.txt', 3584, 124, 'ACTIVE', NULL);

/* ============ 首页 Banner ============ */
IF NOT EXISTS (SELECT 1 FROM banner WHERE title = N'2027 考研春季全程班')
    INSERT INTO banner (title, image_url, link_url, sort, status, start_at, end_at)
    VALUES (N'2027 考研春季全程班', '/seed/banner-1.svg', '/courses', 30, 'ACTIVE', NULL, NULL);

IF NOT EXISTS (SELECT 1 FROM banner WHERE title = N'专业课一对一辅导')
    INSERT INTO banner (title, image_url, link_url, sort, status, start_at, end_at)
    VALUES (N'专业课一对一辅导', '/seed/banner-2.svg', '/courses', 40, 'ACTIVE', NULL, NULL);

PRINT '资讯 / 资料 / Banner 补充数据执行完成';
