import { inputDate } from '../../../../utils/inputDate';
import ConfirmDisbursement from '../../../../components/Modal/ConfirmDisbursement';
import { planSupplies } from "./planSupplies";
// Trang Lập kế hoạch & Phân bổ kinh phí mua sắm đồ dùng, thiết bị cho học sinh (Fundraiser)
// Kết nối API Backend Spring Boot:
// - GET /fundraiser/distributions, GET /fundraiser/distributions/{id}
// - POST /fundraiser/distributions, PUT /fundraiser/distributions/{id}/disburse
import { useCallback, useState, useEffect, useMemo } from "react";
import {
  getFundraiserStudents,
  getStudentById,
} from "../../../../services/studentService";
import {
  getFundraiserCampaigns,
  getAllCampaigns,
} from "../../../../services/campaignService";
import {
  getAllDistributions,
  getDistributionById,
  createDistribution,
  disburseDistribution,
} from "../../../../services/distributionService";
import Card from "../../../../components/Card/Card";
import Table from "../../../../components/Table/Table";
import Button from "../../../../components/Button/Button";
import Input from "../../../../components/Input/Input";
import Modal from "../../../../components/Modal/Modal";
import Loading from "../../../../components/Loading/Loading";
import EmptyState from "../../../../components/EmptyState/EmptyState";
import { useNotification } from "../../../../components/Notification/Notification";
import { formatDate, formatCurrency } from "../../../../utils/formatters";
import {
  FiSend,
  FiCheck,
  FiUsers,
  FiFilter,
  FiSearch,
  FiEye,
  FiPhone,
  FiUser,
  FiCheckCircle,
  FiClock,
  FiAlertTriangle,
  FiXCircle,
} from "react-icons/fi";
import "./SuppliesDistribution.css";

const SuppliesDistribution = () => {
  const [confirmRow, setConfirmRow] = useState(null);
  const { addToast } = useNotification();

  const [loading, setLoading] = useState(true);
  const [students, setStudents] = useState([]);
  const [campaigns, setCampaigns] = useState([]);
  const [distributions, setDistributions] = useState([]);
  const [submitting, setSubmitting] = useState(false);

  // Filter & Search học sinh
  const [filterType, setFilterType] = useState("ALL");
  const [studentKeyword, setStudentKeyword] = useState("");
  const [searchingStudents, setSearchingStudents] = useState(false);

  // Modal Chi tiết học sinh
  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [detailStudent, setDetailStudent] = useState(null);

  // Modal Chi tiết đợt phân bổ
  const [distDetailOpen, setDistDetailOpen] = useState(false);
  const [distDetailLoading, setDistDetailLoading] = useState(false);
  const [selectedDist, setSelectedDist] = useState(null);
  const [disbursingId, setDisbursingId] = useState(null);

  // Form phân bổ kinh phí đồ dùng
  const [selectedCampaignId, setSelectedCampaignId] = useState("");
  const [tenDot, setTenDot] = useState("");
  const [shared, setShared] = useState(true);
  const [soTienChung, setSoTienChung] = useState("");
  const [soTienMoiEm, setSoTienMoiEm] = useState("");
  const [loadFailed, setLoadFailed] = useState(false);
  const [ngayTrao, setNgayTrao] = useState(
    () => inputDate(),
  );
  const [ghiChuChung, setGhiChuChung] = useState("");
  const [selectedStudentIds, setSelectedStudentIds] = useState([]);

  const loadData = useCallback(async () => {
    try {
      setLoading(true);
      setLoadFailed(false);
      const [campRes, distRes] = await Promise.all([
        getFundraiserCampaigns().catch(() =>
          getAllCampaigns({ size: 100 }).then((r) => r.data || []),
        ),
        getAllDistributions(),
      ]);

      const rawCampList = Array.isArray(campRes)
        ? campRes
        : campRes?.data || [];
      const eligibleCampaigns = rawCampList.filter((c) => {
        const st = String(c.trangThai || c.trangthai || "").toUpperCase();
        return st === "DADUYET" || st === "KETTHUC";
      });
      const distList = distRes?.data || [];

      setCampaigns(eligibleCampaigns);
      setDistributions(distList);

      if (eligibleCampaigns.length > 0) {
        const firstWithFund =
          eligibleCampaigns.find((c) => Number(c.tongTienDaNhan || 0) > 0) ||
          eligibleCampaigns[0];
        setSelectedCampaignId(current => current ||
          String(firstWithFund.maBaiTaiTro || firstWithFund.id),
        );
      }

    } catch {
      setLoadFailed(true);
      addToast("Không thể tải dữ liệu phân bổ", "error");
    } finally {
      setLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const selectedCampaign = useMemo(
    () =>
      campaigns.find(
        (c) => String(c.maBaiTaiTro || c.id) === String(selectedCampaignId),
      ),
    [campaigns, selectedCampaignId],
  );

  const campaignFundAvailable = Number(
    selectedCampaign?.tongTienDaNhan || selectedCampaign?.tongtienDaNhan || 0,
  );
  const allocatedForCampaign = useMemo(() => {
    if (!selectedCampaignId) return 0;
    return distributions
      .filter((d) => {
        const campId = d.maBaiTaiTro || d.mabaitaitro;
        const st = String(d.trangThai || d.trangthai || "").toUpperCase();
        return String(campId) === String(selectedCampaignId) && st !== "TUCHOI";
      })
      .reduce((sum, d) => sum + Number(d.tongTien ?? d.tongtien ?? 0), 0);
  }, [distributions, selectedCampaignId]);

  const campaignFundRemaining = Math.max(
    0,
    campaignFundAvailable - allocatedForCampaign,
  );
  const { amount, totalPlannedAmount, allocation } = planSupplies({
    shared, soTienChung, soTienMoiEm, selectedStudentIds, students, ghiChuChung,
  });
  const isOverBudget =
    selectedCampaign && totalPlannedAmount > campaignFundRemaining;

  const handleSearchStudents = async (kw) => {
    setStudentKeyword(kw);
    try {
      setSearchingStudents(true);
      const list = await getFundraiserStudents(kw);
      setStudents(list || []);
    } catch (err) {
      addToast(err?.message || "Lỗi khi tìm kiếm học sinh", "error");
    } finally {
      setSearchingStudents(false);
    }
  };

  const handleOpenStudentDetail = async (e, st) => {
    e.stopPropagation();
    const id = st.maHocSinh || st.mahocsinh;
    setDetailStudent(st);
    setDetailModalOpen(true);
    try {
      const fresh = await getStudentById(id);
      if (fresh) setDetailStudent(fresh);
    } catch {
      // keep existing
    }
  };

  const filteredStudents = students.filter((s) => {
    if (filterType === "ALL") return true;
    const loai = String(s.loaiHoTro || s.loaihotro || "").toLowerCase();
    return loai.includes(filterType.toLowerCase());
  });

  const handleToggleSelectAll = () => {
    if (
      selectedStudentIds.length === filteredStudents.length &&
      filteredStudents.length > 0
    ) {
      setSelectedStudentIds([]);
    } else {
      setSelectedStudentIds(
        filteredStudents.map((s) => s.maHocSinh || s.mahocsinh),
      );
    }
  };

  const handleToggleStudent = (id) => {
    setSelectedStudentIds((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id],
    );
  };

  const handleCreateDistribution = async (e) => {
    e.preventDefault();
    if (!selectedCampaignId) {
      addToast("Vui lòng chọn chiến dịch nguồn kinh phí (đã duyệt)", "warning");
      return;
    }
    if (!shared && !selectedStudentIds.length) {
      addToast("Vui lòng chọn học sinh được nhận phân bổ", "warning");
      return;
    }
    const titleTrimmed = tenDot.trim();
    if (titleTrimmed.length < 5 || titleTrimmed.length > 255) {
      addToast("Tiêu đề đợt phân bổ phải từ 5 đến 255 ký tự", "warning");
      return;
    }
    if (!Number.isFinite(amount) || amount < 1000) {
      addToast(
        shared ? "Tổng kinh phí tối thiểu là 1.000 đồng" : "Giá trị mỗi suất tối thiểu là 1.000 đồng",
        "warning",
      );
      return;
    }
    if (isOverBudget) {
      addToast(
        `Tổng tiền phân bổ (${formatCurrency(totalPlannedAmount)}) vượt quá số dư khả dụng (${formatCurrency(campaignFundRemaining)})!`,
        "warning",
      );
      return;
    }

    try {
      setSubmitting(true);
      const created = await createDistribution({
        maBaiTaiTro: Number(selectedCampaignId),
        tenDot: titleTrimmed,
        ngayTrao,
        ...allocation,
      });

      addToast(
        `Đã lập kế hoạch phân bổ đồ dùng #PB${created?.maDotPhanBo || ""} (${formatCurrency(totalPlannedAmount)}) với trạng thái Chờ Hiệu trưởng duyệt!`,
        "success",
      );
      setSelectedStudentIds([]);
      setSoTienChung("");
      setSoTienMoiEm("");
      setTenDot("");
      setGhiChuChung("");
      loadData();
    } catch (err) {
      const msg =
        err?.response?.data?.message ||
        err?.message ||
        "Lỗi khi lập kế hoạch phân bổ đồ dùng";
      addToast(msg, "error");
    } finally {
      setSubmitting(false);
    }
  };

  const handleOpenDistDetail = async (row) => {
    const id = row.maDotPhanBo || row.id;
    setSelectedDist(row);
    setDistDetailOpen(true);
    try {
      setDistDetailLoading(true);
      const fresh = await getDistributionById(id);
      if (fresh) setSelectedDist(fresh);
    } catch (err) {
      addToast(err?.message || "Không thể tải chi tiết đợt phân bổ", "error");
    } finally {
      setDistDetailLoading(false);
    }
  };

  const handleDisburse = async (row) => {
    const id = row.maDotPhanBo || row.id;
    try {
      setDisbursingId(id);
      const updated = await disburseDistribution(id);
      addToast(
        `Đã xác nhận hoàn tất trao quà/đồ dùng đợt #PB${id} (DATRAO)!`,
        "success",
      );
      if (selectedDist && Number(selectedDist.maDotPhanBo) === Number(id)) {
        setSelectedDist(updated);
      }
      loadData();
    } catch (err) {
      const msg =
        err?.response?.data?.message ||
        err?.message ||
        "Không thể xác nhận hoàn tất giải ngân";
      addToast(msg, "error");
    } finally {
      setDisbursingId(null);
    }
  };

  const renderStatusBadge = (val) => {
    const s = String(val || "").toUpperCase();
    if (s === "DATRAO") {
      return (
        <span className="status-badge badge--approved">
          <FiCheckCircle /> Đã trao tặng
        </span>
      );
    }
    if (s === "DADUYET") {
      return (
        <span className="status-badge dist-status-approved">
          <FiCheck /> Đã duyệt (Chờ trao)
        </span>
      );
    }
    if (s === "TUCHOI") {
      return (
        <span className="status-badge badge--rejected">
          <FiXCircle /> Đã bị từ chối
        </span>
      );
    }
    return (
      <span className="status-badge badge--pending dist-status-pending">
        <FiClock /> Chờ Hiệu trưởng duyệt
      </span>
    );
  };

  const distColumns = [
    {
      key: "maDotPhanBo",
      title: "Mã đợt",
      width: "85px",
      render: (val, row) => `#PB${val || row.id}`,
    },
    {
      key: "tenDot",
      title: "Tên đợt phân bổ",
      render: (val, row) => (
        <div>
          <div className="font-semibold text-primary">{val || row.tendot}</div>
          {row.tieuDeBaiTaiTro && (
            <div className="text-muted text-sm">
              Chiến dịch: {row.tieuDeBaiTaiTro}
            </div>
          )}
        </div>
      ),
    },
    {
      key: "tongTien",
      title: "Tổng giá trị (VNĐ)",
      width: "150px",
      align: "right",
      render: (val, row) => (
        <span className="font-bold text-success">
          {formatCurrency(val ?? row.tongtien ?? 0)}
        </span>
      ),
    },
    {
      key: "ngayTrao",
      title: "Ngày trao",
      width: "120px",
      render: (val, row) =>
        val || row.ngaytrao ? formatDate(val || row.ngaytrao) : "—",
    },
    {
      key: "trangThai",
      title: "Trạng thái",
      width: "185px",
      render: (val, row) => {
        const st = String(val || row.trangthai || "").toUpperCase();
        return (
          <div>
            {renderStatusBadge(st)}
            {st === "TUCHOI" && row.lyDoTuChoi && (
              <div className="text-danger text-sm" style={{ marginTop: 4 }}>
                Lý do: {row.lyDoTuChoi}
              </div>
            )}
          </div>
        );
      },
    },
    {
      key: "actions",
      title: "Thao tác",
      width: "215px",
      render: (_, row) => {
        const id = row.maDotPhanBo || row.id;
        const st = String(row.trangThai || row.trangthai || "").toUpperCase();
        return (
          <div className="dist-actions-cell">
            <Button
              size="sm"
              variant="outline"
              onClick={() => handleOpenDistDetail(row)}
            >
              <FiEye /> Chi tiết
            </Button>
            {st === "DADUYET" && (
              <Button
                size="sm"
                variant="primary"
                loading={disbursingId === id}
                onClick={() => setConfirmRow(row)}
              >
                <FiCheckCircle /> Xác nhận trao
              </Button>
            )}
          </div>
        );
      },
    },
  ];

  if (loadFailed) return (
    <div role="alert">Chưa tải được số dư phân bổ. <Button onClick={loadData}>Thử lại</Button></div>
  );

  if (loading)
    return <Loading text="Đang tải dữ liệu phân bổ đồ dùng & thiết bị..." />;

  return (
    <div className="supplies-distribution-page">
      <div className="page-header">
        <div>
          <h1 className="page-title">Phân Bổ Kinh Phí Đồ Dùng & Thiết Bị</h1>
          <p className="page-subtitle">
            Lập kế hoạch mua sắm, trao tặng thiết bị và đồ dùng học tập chuyên
            biệt cho học sinh theo nguồn quỹ chiến dịch.
          </p>
        </div>
      </div>

      <div className={shared ? "supplies-shared" : "distribution-grid"}>
        {/* Form phân bổ */}
        <div className="distribution-form-col">
          <Card title="Lập đợt phân bổ đồ dùng mới">
            <form onSubmit={handleCreateDistribution} className="dist-form">
              <label className="input-wrap">
                <span className="input-label">Hình thức phân bổ</span>
                <select className="input-field" value={shared ? "shared" : "individual"}
                  disabled={submitting}
                  onChange={(e) => {
                    const useShared = e.target.value === "shared";
                    setShared(useShared);
                    setSelectedStudentIds([]);
                    if (!useShared) handleSearchStudents("");
                  }}>
                  <option value="shared">Dùng chung cho lớp hoặc toàn trường</option>
                  <option value="individual">Cấp riêng từng học sinh</option>
                </select>
              </label>
              {shared && (
                <p className="supplies-tip">
                  Nhập tổng tiền mua sắm một lần. Ví dụ, mua 5 đàn cho phòng âm nhạc hết 10 triệu đồng
                  thì nhập 10.000.000 đồng, không chia theo số học sinh.
                </p>
              )}
              <div className="input-wrap">
                <label className="input-label">
                  Nguồn quỹ từ chiến dịch (Đã duyệt / Hoàn tất)
                </label>
                <select
                  className="input-field"
                  value={selectedCampaignId}
                  onChange={(e) => setSelectedCampaignId(e.target.value)}
                >
                  {campaigns.length === 0 && (
                    <option value="">
                      -- Chưa có chiến dịch nào được duyệt --
                    </option>
                  )}
                  {campaigns.map((c) => {
                    const id = c.maBaiTaiTro || c.id;
                    const received = Number(
                      c.tongTienDaNhan || c.tongtienDaNhan || 0,
                    );
                    return (
                      <option key={id} value={id}>
                        {c.tieuDe || c.tieude} (Quỹ đã nhận:{" "}
                        {formatCurrency(received)})
                      </option>
                    );
                  })}
                </select>
                {selectedCampaign && (
                  <div className="dist-budget-hint">
                    Quỹ đã nhận:{" "}
                    <strong>{formatCurrency(campaignFundAvailable)}</strong>
                    {" • "}Đã lập phân bổ:{" "}
                    <strong>{formatCurrency(allocatedForCampaign)}</strong>
                    {" • "}Số dư khả dụng còn lại:{" "}
                    <strong className={campaignFundRemaining > 0 ? "dist-budget-ok" : "text-danger"}>
                      {formatCurrency(campaignFundRemaining)}
                    </strong>
                  </div>
                )}
              </div>

              <Input
                label={shared ? "Tên hạng mục dùng chung" : "Tên đợt trao tặng đồ dùng / thiết bị"}
                name="supply-title"
                placeholder={shared ? "Ví dụ: Trang bị 5 đàn organ cho phòng âm nhạc" : "Ví dụ: Tặng dụng cụ học tập"}
                maxLength={255}
                value={tenDot}
                onChange={(e) => setTenDot(e.target.value)}
                required
                helpText="Từ 5 đến 255 ký tự"
              />

              <div className="two-cols">
                <Input
                  type="number"
                  label={shared ? "Tổng kinh phí mua sắm (VNĐ)" : "Giá trị hỗ trợ mỗi em (VNĐ)"}
                  name="supply-amount"
                  min={1000}
                  max={9999999999999.99}
                  step="0.01"
                  value={shared ? soTienChung : soTienMoiEm}
                  onChange={(e) => (shared ? setSoTienChung : setSoTienMoiEm)(e.target.value)}
                  required
                />
                <Input
                  type="date"
                  label="Ngày dự kiến trao"
                  value={ngayTrao}
                  onChange={(e) => setNgayTrao(e.target.value)}
                  required
                />
              </div>

              <Input
                label={shared ? "Số lượng và nơi sử dụng" : "Ghi chú vật phẩm / thiết bị"}
                name="supply-notes"
                maxLength={255}
                value={ghiChuChung}
                onChange={(e) => setGhiChuChung(e.target.value)}
                placeholder={shared ? "Ví dụ: 5 đàn organ, phòng âm nhạc tầng 2" : "Ví dụ: Bộ học liệu Braille"}
              />

              <div className="calc-summary-box">
                {!shared && <div className="calc-row">
                  <span>Số học sinh được nhận:</span>
                  <span className="font-bold text-primary">
                    {selectedStudentIds.length} em
                  </span>
                </div>}
                <div className="calc-row">
                  <span>Tổng giá trị đợt phân bổ:</span>
                  <span
                    className={`font-bold text-lg ${isOverBudget ? "text-danger" : "text-success"}`}
                  >
                    {amount > 0 ? formatCurrency(totalPlannedAmount) : "Chưa nhập"}
                  </span>
                </div>
              </div>

              {isOverBudget && (
                <div className="dist-overbudget-alert">
                  <FiAlertTriangle className="dist-overbudget-icon" />
                  <span>
                    Tổng tiền phân bổ vượt quá số dư khả dụng còn lại (
                    {formatCurrency(campaignFundRemaining)})!
                  </span>
                </div>
              )}

              <Button
                type="submit"
                variant="primary"
                fullWidth
                size="lg"
                loading={submitting}
                disabled={
                  (!shared && selectedStudentIds.length === 0) ||
                  isOverBudget ||
                  !selectedCampaignId
                }
              >
                <FiSend /> Gửi kế hoạch phân bổ
              </Button>
            </form>
          </Card>
        </div>

        {/* Danh sách học sinh chọn */}
        {!shared && <div className="student-selection-col">
          <Card
            title={
              <div className="card-title-flex">
                <span className="title-with-count">
                  <FiUsers /> Chọn học sinh nhận hỗ trợ (
                  {selectedStudentIds.length}/{filteredStudents.length})
                </span>
                <button
                  type="button"
                  className="btn-select-all"
                  onClick={handleToggleSelectAll}
                >
                  {selectedStudentIds.length === filteredStudents.length &&
                  filteredStudents.length > 0
                    ? "Bỏ chọn tất cả"
                    : "Chọn tất cả"}
                </button>
              </div>
            }
          >
            <div className="dist-student-search-wrap">
              <FiSearch className="dist-student-search-icon" />
              <input
                type="text"
                className="input-field dist-student-search-input"
                placeholder="Tìm học sinh theo tên, lớp hoặc hoàn cảnh..."
                value={studentKeyword}
                onChange={(e) => handleSearchStudents(e.target.value)}
              />
            </div>

            <div className="student-filter-chips">
              <span className="filter-chip-label">
                <FiFilter /> Lọc:
              </span>
              <button
                type="button"
                className={`chip ${filterType === "ALL" ? "active" : ""}`}
                onClick={() => setFilterType("ALL")}
              >
                Tất cả
              </button>
              <button
                type="button"
                className={`chip ${filterType === "khiếm thị" ? "active" : ""}`}
                onClick={() => setFilterType("khiếm thị")}
              >
                Khiếm thị
              </button>
              <button
                type="button"
                className={`chip ${filterType === "nhìn kém" ? "active" : ""}`}
                onClick={() => setFilterType("nhìn kém")}
              >
                Nhìn kém
              </button>
              <button
                type="button"
                className={`chip ${filterType === "vận động" ? "active" : ""}`}
                onClick={() => setFilterType("vận động")}
              >
                Vận động
              </button>
            </div>

            {searchingStudents ? (
              <Loading rows={3} type="skeleton" />
            ) : filteredStudents.length === 0 ? (
              <EmptyState
                title="Không tìm thấy học sinh"
                description="Không có học sinh nào khớp với từ khóa hoặc bộ lọc đã chọn."
              />
            ) : (
              <div className="students-checkbox-list">
                {filteredStudents.map((st) => {
                  const stId = st.maHocSinh || st.mahocsinh;
                  const isChecked = selectedStudentIds.includes(stId);
                  return (
                    <div
                      key={stId}
                      className={`student-item-check ${isChecked ? "selected" : ""}`}
                      onClick={() => handleToggleStudent(stId)}
                    >
                      <input
                        type="checkbox"
                        checked={isChecked}
                        onChange={() => {}}
                      />
                      <div className="student-check-info">
                        <div className="student-check-name">
                          {st.hoTen || st.hoten}
                        </div>
                        <div className="student-check-sub">
                          {st.lop} • Hoàn cảnh:{" "}
                          <strong>{st.loaiHoTro || st.loaihotro}</strong>
                        </div>
                      </div>
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={(e) => handleOpenStudentDetail(e, st)}
                        title="Xem chi tiết hồ sơ học sinh"
                      >
                        <FiEye />
                      </Button>
                    </div>
                  );
                })}
              </div>
            )}
          </Card>
        </div>}
      </div>

      {/* Lịch sử các đợt phân bổ */}
      <Card
        title={`Danh sách các đợt phân bổ (${distributions.length})`}
        padding={false}
      >
        <Table
          columns={distColumns}
          data={distributions}
          rowKey="maDotPhanBo"
          emptyTitle="Chưa có đợt phân bổ nào"
          emptyDescription="Chưa có kế hoạch phân bổ nào được lập."
        />
      </Card>

      {/* Modal Chi tiết đợt phân bổ */}
      <Modal
        isOpen={distDetailOpen}
        onClose={() => setDistDetailOpen(false)}
        title={`Chi tiết kế hoạch phân bổ #PB${selectedDist?.maDotPhanBo || selectedDist?.id || ""}`}
        size="lg"
        footer={
          <div className="modal-buttons">
            {selectedDist &&
              String(selectedDist.trangThai).toUpperCase() === "DADUYET" && (
                <Button
                  variant="primary"
                  loading={
                    disbursingId ===
                    (selectedDist.maDotPhanBo || selectedDist.id)
                  }
                  onClick={() => setConfirmRow(selectedDist)}
                >
                  <FiCheckCircle /> Xác nhận hoàn tất giải ngân (DATRAO)
                </Button>
              )}
            <Button variant="outline" onClick={() => setDistDetailOpen(false)}>
              Đóng
            </Button>
          </div>
        }
      >
        {distDetailLoading && !selectedDist?.chiTietPhanBo?.length ? (
          <Loading text="Đang tải chi tiết phân bổ..." />
        ) : (
          selectedDist && (
            <div className="dist-detail-body">
              <div className="dist-detail-summary">
                <div className="dist-detail-header">
                  <h3 className="dist-detail-title">
                    {selectedDist.tenDot}
                  </h3>
                  {renderStatusBadge(selectedDist.trangThai)}
                </div>
                <div className="dist-detail-grid">
                  <div>
                    Chiến dịch:{" "}
                    <strong>
                      {selectedDist.tieuDeBaiTaiTro ||
                        `#${selectedDist.maBaiTaiTro}`}
                    </strong>
                  </div>
                  <div>
                    Tổng giá trị:{" "}
                    <strong className="dist-budget-ok">
                      {formatCurrency(selectedDist.tongTien || 0)}
                    </strong>
                  </div>
                  <div>
                    Ngày trao:{" "}
                    <strong>
                      {selectedDist.ngayTrao
                        ? formatDate(selectedDist.ngayTrao)
                        : "—"}
                    </strong>
                  </div>
                  <div>
                    Cán bộ lập: <strong>{selectedDist.tenCanBo || "—"}</strong>
                  </div>
                  {selectedDist.tenHieuTruong && (
                    <div>
                      Hiệu trưởng duyệt:{" "}
                      <strong>{selectedDist.tenHieuTruong}</strong>
                    </div>
                  )}
                </div>
              </div>

              {selectedDist.chiTietPhanBo?.some(ct => ct.maHocSinh == null) ? (
                <div>
                  <h4 className="dist-detail-table-title">Hạng mục dùng chung</h4>
                  <p>{selectedDist.chiTietPhanBo[0].ghiChu || "Dùng chung, không phân bổ theo học sinh."}</p>
                </div>
              ) : <div>
                <h4 className="dist-detail-table-title">
                  Danh sách học sinh thụ hưởng (
                  {(selectedDist.chiTietPhanBo || []).length} em)
                </h4>
                {(selectedDist.chiTietPhanBo || []).length === 0 ? (
                  <p className="text-muted">
                    Chưa có chi tiết học sinh cho đợt phân bổ này.
                  </p>
                ) : (
                  <div className="statement-table-wrap">
                    <table className="statement-table">
                      <thead>
                        <tr>
                          <th className="dist-col-stt">
                            STT
                          </th>
                          <th>Học sinh</th>
                          <th>Lớp</th>
                          <th className="dist-col-amount">Giá trị (VNĐ)</th>
                          <th>Người nhận thay</th>
                          <th>Ghi chú</th>
                        </tr>
                      </thead>
                      <tbody>
                        {selectedDist.chiTietPhanBo.map((ct, idx) => (
                          <tr key={ct.maChiTietPhanBo || idx}>
                            <td className="text-center">{idx + 1}</td>
                            <td className="font-semibold">
                              {ct.tenHocSinh || `#HS${ct.maHocSinh}`}
                            </td>
                            <td>{ct.lop || "—"}</td>
                            <td className="dist-cell-amount">
                              {formatCurrency(ct.soTien || 0)}
                            </td>
                            <td>{ct.nguoiNhan || "—"}</td>
                            <td className="dist-cell-note">
                              {ct.ghiChu || "—"}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>}
            </div>
          )
        )}
      </Modal>

      {/* Modal Chi tiết học sinh */}
      <Modal
        isOpen={detailModalOpen}
        onClose={() => setDetailModalOpen(false)}
        title={`Hồ sơ học sinh #HS${detailStudent?.maHocSinh || detailStudent?.id || ""}`}
        size="md"
        footer={
          <Button variant="outline" onClick={() => setDetailModalOpen(false)}>
            Đóng
          </Button>
        }
      >
        {detailStudent && (
          <div className="dist-student-modal-body">
            <div>
              <strong>Họ và tên:</strong>{" "}
              {detailStudent.hoTen || detailStudent.hoten}
            </div>
            <div>
              <strong>Lớp:</strong> {detailStudent.lop} •{" "}
              <strong>Giới tính:</strong>{" "}
              {String(detailStudent.gioiTinh).toUpperCase() === "NU"
                ? "Nữ"
                : "Nam"}
            </div>
            <div>
              <strong>Ngày sinh:</strong>{" "}
              {detailStudent.ngaySinh
                ? formatDate(detailStudent.ngaySinh)
                : "—"}
            </div>
            <div>
              <strong>Loại hình hỗ trợ:</strong>{" "}
              {detailStudent.loaiHoTro || detailStudent.loaihotro}
            </div>
            {detailStudent.moTa && (
              <div>
                <strong>Mô tả:</strong> {detailStudent.moTa}
              </div>
            )}
            <div className="dist-student-parent-box">
              <div>
                <FiUser className="dist-inline-icon" />
                <strong>Phụ huynh:</strong>{" "}
                {detailStudent.tenPhuHuynh || "Chưa cập nhật"}
              </div>
              {detailStudent.sdtPhuHuynh && (
                <div>
                  <FiPhone className="dist-inline-icon" />
                  <strong>SĐT:</strong> {detailStudent.sdtPhuHuynh}
                </div>
              )}
            </div>
          </div>
        )}
      </Modal>
      <ConfirmDisbursement row={confirmRow} onClose={() => setConfirmRow(null)} onConfirm={handleDisburse} />
    </div>
  );
};

export default SuppliesDistribution;
