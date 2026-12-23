import { classOptions as getClasses, filterStudents } from '../../../../utils/studentFilters';
import Pagination from '../../../../components/Pagination/Pagination';
import { useState, useEffect, useCallback, useMemo, useRef } from 'react';
import { FiPlus, FiUpload, FiSearch, FiEdit2, FiTrash2 } from 'react-icons/fi';
import Table from '../../../../components/Table/Table';
import Modal from '../../../../components/Modal/Modal';
import Button from '../../../../components/Button/Button';
import ImportStudentModal from '../../../../components/ImportStudentModal/ImportStudentModal';
import { useNotification } from '../../../../components/Notification/Notification';
import {
  getFundraiserStudents, createStudent, updateStudent, deleteStudent
} from '../../../../services/studentService';
import { getAllUsers } from '../../../../services/userService';
import './StudentManagement.css';

const EMPTY_FORM = {
  hoten: '',
  maPhuHuynh: '',
  ngaysinh: '',
  gioitinh: 'NAM',
  lop: '',
  loaiHoTro: '',
  moTa: '',
};

const StudentManagement = () => {
  const { addToast } = useNotification();
  const [allStudents, setStudents] = useState([]);
  const [parentUsers, setParentUsers] = useState([]);
  const [loadFailed, setLoadFailed] = useState(false);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [filterClass, setFilterClass] = useState('');
  const [isImportOpen, setIsImportOpen] = useState(false);
  const [modalType, setModalType] = useState(null); // 'add' | 'edit' | 'delete'
  const [selectedStudent, setSelectedStudent] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [formErrors, setFormErrors] = useState({});
  const [actionLoading, setActionLoading] = useState(false);

  const sequence = useRef(0);
  const fetchStudents = useCallback(async () => {
    const request = ++sequence.current;
    setLoadFailed(false);
    setLoading(true);
    try {
      const list = await getFundraiserStudents();
      if (request !== sequence.current) return;
      setStudents(list);
      setFilterClass(current => getClasses(list).includes(current) ? current : '');
    } catch {
      if (request === sequence.current) setLoadFailed(true);
    } finally {
      if (request === sequence.current) setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchStudents();
    getAllUsers({ roleId: 5 })
      .then(res => setParentUsers(res.data || res || []))
      .catch(() => addToast('Không tải được danh sách phụ huynh', 'error'));
  }, [fetchStudents, addToast]);

  const openAdd = () => {
    setForm(EMPTY_FORM);
    setFormErrors({});
    setModalType('add');
  };

  const openEdit = (stu) => {
    setSelectedStudent(stu);
    setForm({
      hoten: stu.hoTen || stu.hoten || '',
      maPhuHuynh: stu.maPhuHuynh ?? stu.maphuhuynh ?? '',
      ngaysinh: stu.ngaySinh || stu.ngaysinh || '',
      gioitinh: String(stu.gioiTinh || stu.gioitinh || '').toUpperCase(),
      lop: stu.lop || '',
      loaiHoTro: stu.loaiHoTro || '',
      moTa: stu.moTa || '',
    });
    setFormErrors({});
    setModalType('edit');
  };

  const openDelete = (stu) => {
    setSelectedStudent(stu);
    setModalType('delete');
  };

  const closeModal = () => {
    setModalType(null);
    setSelectedStudent(null);
  };

  const validate = () => {
    const errs = {};
    if (!form.hoten?.trim()) errs.hoten = 'Vui lòng nhập họ và tên học sinh';
    if (!form.lop?.trim()) errs.lop = 'Vui lòng nhập lớp';
    return errs;
  };

  const handleSave = async () => {
    const errs = validate();
    if (Object.keys(errs).length) {
      setFormErrors(errs);
      return;
    }
    setActionLoading(true);
    try {
      if (modalType === 'add') {
        await createStudent(form);
        addToast('Đã thêm học sinh mới thành công', 'success');
      } else {
        await updateStudent(selectedStudent.mahocsinh, form);
        addToast('Đã cập nhật thông tin học sinh', 'success');
      }
      fetchStudents();
      closeModal();
    } catch (err) {
      addToast(err.message || 'Có lỗi xảy ra', 'error');
    } finally {
      setActionLoading(false);
    }
  };

  const handleDelete = async () => {
    setActionLoading(true);
    try {
      await deleteStudent(selectedStudent.mahocsinh);
      addToast('Đã xóa học sinh khỏi danh sách', 'success');
      fetchStudents();
      closeModal();
    } catch (err) {
      addToast(err.message || 'Có lỗi xảy ra', 'error');
    } finally {
      setActionLoading(false);
    }
  };

  const getParentName = (parentId, row) => {
    if (row?.tenPhuHuynh) return row.tenPhuHuynh;
    const p = parentUsers.find((u) => u.maNguoiDung === parentId);
    return p ? p.hoten : (parentId ? `PH #${parentId}` : 'Chưa gắn');
  };

  // Lấy danh sách lớp duy nhất
  const uniqueClasses = useMemo(() => getClasses(allStudents), [allStudents]);
  const students = useMemo(() => filterStudents(allStudents, search, filterClass),
    [allStudents, search, filterClass]);

  const columns = [
    { key: '_stt', title: 'STT', width: 56 },
    {
      key: 'hoten',
      title: 'Họ và tên học sinh',
      render: (_, row) => (
        <div>
          <span className="stu-name">{row.hoten}</span>
          <span className="stu-id">Mã: #{row.mahocsinh}</span>
        </div>
      ),
    },
    { key: 'lop', title: 'Lớp', width: 80, align: 'center', render: (v) => <strong className="stu-class">{v}</strong> },
    {
      key: 'gioitinh',
      title: 'Giới tính',
      width: 90,
      align: 'center',
      render: (v) => {
        if (v === 'KHAC') return 'Khác';
        const isFemale = /^(nữ|nu)$/i.test(String(v || '').trim());
        return (
          <span className={`gioitinh-tag ${isFemale ? 'gioitinh-tag--nu' : 'gioitinh-tag--nam'}`}>
            {isFemale ? 'Nữ' : 'Nam'}
          </span>
        );
      },
    },
    { key: 'ngaysinh', title: 'Ngày sinh', width: 110, render: (v) => v || '—' },
    { key: 'parent', title: 'Phụ huynh đại diện', render: (_, row) => getParentName(row.mahuuhuynh, row) },
    {
      key: 'hoancanh',
      title: 'Hoàn cảnh / Khuyết tật',
      render: (_, row) => <span className="stu-condition">{row.moTa || row.loaiHoTro || '—'}</span>,
    },
    {
      key: 'action',
      title: 'Hành động',
      width: 100,
      render: (_, row) => (
        <div className="stu-actions">
          <button className="stu-btn stu-btn--edit" onClick={() => openEdit(row)} title="Chỉnh sửa">
            <FiEdit2 />
          </button>
          <button className="stu-btn stu-btn--delete" onClick={() => openDelete(row)} title="Xóa">
            <FiTrash2 />
          </button>
        </div>
      ),
    },
  ];

  const [requestedPage, setPage] = useState(1);
  const totalPages = Math.ceil(students.length / 10);
  const page = Math.min(requestedPage, totalPages || 1);
  const offset = (page - 1) * 10;
  const dataWithStt = students.slice(offset, offset + 10).map((row, i) => ({
    ...row, _stt: offset + i + 1,
  }));

  return (
    <div className="student-management">
      <div className="stu-header">
        <div>
          <h1>Quản lý hồ sơ học sinh</h1>
          <p>Danh sách học sinh trường chuyên biệt Nguyễn Đình Chiểu — Khớp bảng HOCSINH</p>
        </div>
        <div className="stu-header-actions">
          <Button variant="outline" onClick={() => setIsImportOpen(true)}>
            <FiUpload /> Nhập từ Excel (.xlsx)
          </Button>
          <Button variant="primary" onClick={openAdd}>
            <FiPlus /> Thêm học sinh
          </Button>
        </div>
      </div>

      {/* Filter bar */}
      <div className="stu-filters">
        <div className="stu-search-wrap">
          <FiSearch className="stu-search-icon" />
          <input
            className="stu-search" aria-label="Tìm học sinh"
            placeholder="Tìm kiếm theo tên học sinh, hoàn cảnh..."
            value={search}
            onChange={(e) => { setPage(1); setSearch(e.target.value); }}
          />
        </div>
        <select aria-label="Lọc theo lớp" className="stu-select" value={filterClass} onChange={(e) => { setPage(1); setFilterClass(e.target.value); }}>
          <option value="">Tất cả các lớp</option>
          {uniqueClasses.map((cls) => (
            <option key={cls} value={cls}>Lớp {cls}</option>
          ))}
        </select>
        <div aria-live="polite" className="stu-count-tag">{loadFailed ? 'Chưa tải được dữ liệu' : loading ? 'Đang tải…' : `Tổng cộng: ${students.length} học sinh`}</div>
      </div>

      {/* Table */}
      <div className="stu-table-card">
        {loadFailed ? (
          <div role="alert">
            Không tải được danh sách học sinh. <Button variant="outline" onClick={fetchStudents}>Thử lại</Button>
          </div>
        ) : <>
        <Table
          columns={columns}
          data={dataWithStt}
          loading={loading}
          rowKey="mahocsinh"
          emptyTitle="Chưa có học sinh nào"
          emptyDescription="Không tìm thấy hồ sơ học sinh phù hợp với bộ lọc."
        />
        <Pagination page={page} totalPages={totalPages} onChange={setPage} />
        </>}
      </div>

      {/* Modal Add / Edit */}
      <Modal
        isOpen={modalType === 'add' || modalType === 'edit'}
        onClose={closeModal}
        title={modalType === 'add' ? 'Thêm học sinh mới' : 'Chỉnh sửa hồ sơ học sinh'}
        size="md"
        footer={
          <>
            <Button variant="outline" onClick={closeModal}>Hủy</Button>
            <Button variant="primary" loading={actionLoading} onClick={handleSave}>
              {modalType === 'add' ? 'Thêm mới' : 'Lưu thay đổi'}
            </Button>
          </>
        }
      >
        <div className="stu-form">
          <div className="stu-form-group">
            <label>Họ và tên học sinh <span className="req">*</span></label>
            <input
              type="text"
              value={form.hoten}
              onChange={(e) => setForm({ ...form, hoten: e.target.value })}
              placeholder="VD: Trần Minh Khang"
            />
            {formErrors.hoten && <span className="stu-err">{formErrors.hoten}</span>}
          </div>

          <div className="stu-form-row">
            <div className="stu-form-group">
              <label>Lớp học <span className="req">*</span></label>
              <input
                type="text"
                value={form.lop}
                onChange={(e) => setForm({ ...form, lop: e.target.value })}
                placeholder="VD: 5A"
              />
              {formErrors.lop && <span className="stu-err">{formErrors.lop}</span>}
            </div>

            <div className="stu-form-group">
              <label>Giới tính</label>
              <select
                value={form.gioitinh}
                onChange={(e) => setForm({ ...form, gioitinh: e.target.value })}
              >
                <option value="NAM">Nam</option>
                <option value="NU">Nữ</option>
                <option value="KHAC">Khác</option>
              </select>
            </div>
          </div>

          <div className="stu-form-row">
            <div className="stu-form-group">
              <label>Ngày sinh</label>
              <input
                type="date"
                value={form.ngaysinh}
                onChange={(e) => setForm({ ...form, ngaysinh: e.target.value })}
              />
            </div>

            <div className="stu-form-group">
              <label>Phụ huynh giám hộ</label>
              <select
                value={form.maPhuHuynh ?? ''}
                onChange={(e) => setForm({ ...form, maPhuHuynh: e.target.value ? Number(e.target.value) : '' })}
              >
                <option value="">-- Chưa gắn phụ huynh --</option>
                {parentUsers.map((p) => (
                  <option key={p.maNguoiDung} value={p.maNguoiDung}>
                    {p.hoten} ({p.email || p.sdt})
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="stu-form-group">
            <label htmlFor="student-support">Loại hỗ trợ</label>
            <input id="student-support" type="text" maxLength={100} value={form.loaiHoTro}
              onChange={e => setForm({ ...form, loaiHoTro: e.target.value })} />
          </div>

          <div className="stu-form-group">
            <label htmlFor="student-description">Hoàn cảnh / Mô tả</label>
            <textarea
              rows={3}
              id="student-description" value={form.moTa}
              onChange={(e) => setForm({ ...form, moTa: e.target.value })}
              placeholder="VD: Khiếm thị hoàn toàn, gia đình hộ nghèo, có năng khiếu âm nhạc..."
            />
          </div>


        </div>
      </Modal>

      {/* Delete Confirm */}
      <Modal
        isOpen={modalType === 'delete'}
        onClose={closeModal}
        title="Xác nhận xóa học sinh"
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={closeModal}>Hủy</Button>
            <Button variant="danger" loading={actionLoading} onClick={handleDelete}>
              Xóa hồ sơ
            </Button>
          </>
        }
      >
        <p>
          Bạn có chắc chắn muốn xóa học sinh <strong>{selectedStudent?.hoten}</strong> (Lớp {selectedStudent?.lop})?
        </p>
        <p className="text-danger text-sm">
          Lưu ý: Dữ liệu phân bổ liên quan đến học sinh này sẽ bị ảnh hưởng.
        </p>
      </Modal>

      {/* Import Modal */}
      <ImportStudentModal
        isOpen={isImportOpen}
        onClose={() => setIsImportOpen(false)}
        onImportSuccess={() => fetchStudents()}
      />
    </div>
  );
};

export default StudentManagement;
