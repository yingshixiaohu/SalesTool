package org.jeecg.modules.salesintel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

public abstract class AbstractSalesIntelCrudController<T, S extends IService<T>>
    extends JeecgController<T, S> {

    protected abstract S service();

    protected abstract Class<T> entityClass();

    protected abstract String exportName();

    @GetMapping("/list")
    public Result<IPage<T>> list(
        T entity,
        @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
        @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
        HttpServletRequest request) {
        QueryWrapper<T> queryWrapper = QueryGenerator.initQueryWrapper(entity, request.getParameterMap());
        Page<T> page = new Page<>(pageNo, pageSize);
        return Result.OK(service().page(page, queryWrapper));
    }

    @PostMapping("/add")
    public Result<String> add(@RequestBody T entity) {
        service().save(entity);
        return Result.OK("新增成功");
    }

    @PutMapping("/edit")
    public Result<String> edit(@RequestBody T entity) {
        service().updateById(entity);
        return Result.OK("编辑成功");
    }

    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam(name = "id") String id) {
        service().removeById(id);
        return Result.OK("删除成功");
    }

    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam(name = "ids") String ids) {
        service().removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功");
    }

    @GetMapping("/queryById")
    public Result<T> queryById(@RequestParam(name = "id") String id) {
        return Result.OK(service().getById(id));
    }

    @GetMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, T entity) {
        return super.exportXls(request, entity, entityClass(), exportName());
    }

    @PostMapping("/importExcel")
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, entityClass());
    }
}
